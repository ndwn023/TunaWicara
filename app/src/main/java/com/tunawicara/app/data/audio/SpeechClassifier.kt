package com.tunawicara.app.data.audio

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.*

data class ClassificationResult(
    val label: String,
    val confidence: Float
)

@Singleton
class SpeechClassifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val NUM_MFCC    = 40
        private const val SAMPLE_RATE = 16000
        // Match librosa.feature.mfcc(n_fft=512) defaults exactly:
        private const val FRAME_SIZE  = 512   // win_length = n_fft
        private const val HOP_SIZE    = 512   // hop_length librosa default
        private const val NUM_FILTERS = 128   // n_mels librosa default
        private const val FFT_SIZE    = 512
        private const val DELTA_N     = 4     // width=9 → n from 1..4
        private const val TOP_DB      = 80f   // power_to_db top_db default
        private const val FEATURE_DIM = 240   // 6 × 40
    }

    private val interpreter: Interpreter by lazy { loadModel() }
    private val labels: List<String> by lazy { loadLabels() }
    private val scalerParams: Pair<FloatArray, FloatArray> by lazy { loadScalerParams() }
    private val melFilterbank: Array<FloatArray> by lazy { buildMelFilterbank() }

    // ── Public API ────────────────────────────────────────────────────────────

    fun classify(wavFilePath: String): ClassificationResult? {
        return try {
            val file = java.io.File(wavFilePath)
            println("SpeechClassifier: file=$wavFilePath exists=${file.exists()} size=${file.length()}")

            val samples = readWav(wavFilePath) ?: run {
                println("SpeechClassifier: readWav returned null")
                return null
            }
            println("SpeechClassifier: samples=${samples.size} (need>=$FRAME_SIZE)")

            if (samples.size < FRAME_SIZE) {
                println("SpeechClassifier: audio too short")
                return null
            }

            println("SpeechClassifier: extracting features...")
            val raw        = extractFeatures(samples)
            println("SpeechClassifier: applying scaler...")
            val normalized = applyScaler(raw)
            println("SpeechClassifier: running inference (${labels.size} classes)...")
            val result = runInference(normalized)
            println("SpeechClassifier: result=${result.label} conf=${result.confidence}")
            result
        } catch (e: Exception) {
            println("SpeechClassifier: EXCEPTION ${e.javaClass.simpleName} – ${e.message}")
            e.printStackTrace()
            null
        }
    }

    // ── Model / asset loading ─────────────────────────────────────────────────

    private fun loadModel(): Interpreter {
        val fd = context.assets.openFd("speech_model.tflite")
        val mappedBuffer = FileInputStream(fd.fileDescriptor).channel
            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        return Interpreter(mappedBuffer)
    }

    private fun loadLabels(): List<String> {
        val text = context.assets.open("labels.json").bufferedReader().readText()
        val arr  = JSONArray(text)
        return List(arr.length()) { arr.getString(it) }
    }

    private fun loadScalerParams(): Pair<FloatArray, FloatArray> {
        val text     = context.assets.open("scaler_params.json").bufferedReader().readText()
        val obj      = JSONObject(text)
        val meanArr  = obj.getJSONArray("mean")
        val scaleArr = obj.getJSONArray("scale")
        val mean  = FloatArray(meanArr.length())  { meanArr.getDouble(it).toFloat() }
        val scale = FloatArray(scaleArr.length()) { scaleArr.getDouble(it).toFloat() }
        return mean to scale
    }

    // ── WAV decoding ──────────────────────────────────────────────────────────

    private fun readWav(path: String): FloatArray? {
        val file = java.io.File(path)
        if (!file.exists()) return null

        return FileInputStream(file).use { fis ->
            val buf = ByteBuffer.wrap(fis.readBytes()).order(ByteOrder.LITTLE_ENDIAN)

            val tag4 = ByteArray(4)
            buf.get(tag4); if (String(tag4) != "RIFF") return null
            buf.int
            buf.get(tag4); if (String(tag4) != "WAVE") return null

            var numChannels   = 1
            var bitsPerSample = 16
            var wavSampleRate = SAMPLE_RATE
            var pcmData: ByteArray? = null

            while (buf.remaining() >= 8) {
                buf.get(tag4)
                val chunkSize = buf.int
                when (String(tag4)) {
                    "fmt " -> {
                        buf.short
                        numChannels   = buf.short.toInt()
                        wavSampleRate = buf.int
                        buf.int
                        buf.short
                        bitsPerSample = buf.short.toInt()
                        val extra = chunkSize - 16
                        if (extra > 0 && buf.remaining() >= extra)
                            buf.position(buf.position() + extra)
                    }
                    "data" -> {
                        val size = minOf(chunkSize, buf.remaining())
                        pcmData = ByteArray(size).also { buf.get(it) }
                    }
                    else -> {
                        val skip = minOf(chunkSize, buf.remaining())
                        if (skip > 0) buf.position(buf.position() + skip)
                    }
                }
            }

            val data = pcmData ?: return null
            val dataBuf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
            val bytesPerSample = (bitsPerSample / 8).coerceAtLeast(1)
            val numSamplesPerChannel = data.size / bytesPerSample / numChannels.coerceAtLeast(1)

            val rawSamples = FloatArray(numSamplesPerChannel) {
                val sample = when (bitsPerSample) {
                    16  -> dataBuf.short.toFloat() / 32768f
                    8   -> ((dataBuf.get().toInt() and 0xFF) / 128f) - 1f
                    else -> dataBuf.short.toFloat() / 32768f
                }
                repeat(numChannels - 1) {
                    when (bitsPerSample) {
                        16  -> dataBuf.short
                        8   -> dataBuf.get()
                        else -> dataBuf.short
                    }
                }
                sample
            }

            if (wavSampleRate != SAMPLE_RATE && wavSampleRate > 0) {
                resample(rawSamples, wavSampleRate, SAMPLE_RATE)
            } else {
                rawSamples
            }
        }
    }

    private fun resample(samples: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        val ratio = fromRate.toDouble() / toRate
        val newLength = (samples.size / ratio).toInt()
        return FloatArray(newLength) { i ->
            val srcIdx = i * ratio
            val lower  = srcIdx.toInt().coerceAtMost(samples.size - 1)
            val upper  = (lower + 1).coerceAtMost(samples.size - 1)
            val frac   = (srcIdx - lower).toFloat()
            samples[lower] * (1f - frac) + samples[upper] * frac
        }
    }

    // ── Feature extraction (matches librosa pipeline exactly) ─────────────────

    /**
     * Matches: librosa.feature.mfcc(y, sr=16000, n_mfcc=40, n_fft=512)
     * + librosa.feature.delta (width=9)
     * + mean/std aggregation
     */
    private fun extractFeatures(samples: FloatArray): FloatArray {
        // Center padding: pad n_fft//2 zeros on each side (librosa center=True default)
        val padSize = FRAME_SIZE / 2
        val padded  = FloatArray(samples.size + 2 * padSize)
        samples.copyInto(padded, padSize)

        val numFrames = (padded.size - FRAME_SIZE) / HOP_SIZE + 1

        // Periodic Hann window (librosa/numpy default for STFT)
        val hann = FloatArray(FRAME_SIZE) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / FRAME_SIZE))).toFloat()
        }

        // Step 1: log-mel spectrogram (all frames)
        //   power spectrogram → mel filterbank → 10*log10 (power_to_db, ref=1)
        val logMelSpec = Array(numFrames) { t ->
            val frame = FloatArray(FRAME_SIZE) { i -> padded[t * HOP_SIZE + i] * hann[i] }

            val real = DoubleArray(FFT_SIZE) { if (it < frame.size) frame[it].toDouble() else 0.0 }
            val imag = DoubleArray(FFT_SIZE)
            fft(real, imag, FFT_SIZE)

            val powerSpec = FloatArray(FFT_SIZE / 2 + 1) { i ->
                (real[i] * real[i] + imag[i] * imag[i]).toFloat()
            }

            // Mel filterbank → power_to_db  (10 * log10, floor at 1e-10)
            FloatArray(NUM_FILTERS) { m ->
                var e = 0f
                val filter = melFilterbank[m]
                for (k in filter.indices) e += filter[k] * powerSpec[k]
                (10.0 * log10(e.coerceAtLeast(1e-10f).toDouble())).toFloat()
            }
        }

        // Step 2: top_db clipping  (librosa power_to_db default top_db=80)
        var globalMax = Float.NEGATIVE_INFINITY
        for (frame in logMelSpec) for (v in frame) if (v > globalMax) globalMax = v
        val floor = globalMax - TOP_DB
        for (frame in logMelSpec) for (i in frame.indices) if (frame[i] < floor) frame[i] = floor

        // Step 3: DCT-II ortho normalization → 40 MFCC per frame
        val mfccFrames = Array(numFrames) { t ->
            FloatArray(NUM_MFCC) { n ->
                var sum = 0.0
                for (m in 0 until NUM_FILTERS)
                    sum += logMelSpec[t][m] * cos(PI * n * (2 * m + 1) / (2.0 * NUM_FILTERS))
                val scale = if (n == 0) sqrt(1.0 / NUM_FILTERS) else sqrt(2.0 / NUM_FILTERS)
                (sum * scale).toFloat()
            }
        }

        // Step 4: delta and delta-delta  (librosa.feature.delta width=9 → DELTA_N=4)
        val deltaFrames  = computeDelta(mfccFrames)
        val delta2Frames = computeDelta(deltaFrames)

        // Step 5: mean + std per coefficient → 240 features
        val features = FloatArray(FEATURE_DIM)
        var offset = 0

        fun appendMeanStd(set: Array<FloatArray>) {
            for (c in 0 until NUM_MFCC) {
                var sum = 0.0
                for (frame in set) sum += frame[c]
                features[offset + c] = (sum / set.size).toFloat()
            }
            for (c in 0 until NUM_MFCC) {
                val mean = features[offset + c].toDouble()
                var varSum = 0.0
                for (frame in set) varSum += (frame[c] - mean).pow(2)
                features[offset + NUM_MFCC + c] = sqrt(varSum / set.size).toFloat()
            }
            offset += NUM_MFCC * 2
        }

        appendMeanStd(mfccFrames)
        appendMeanStd(deltaFrames)
        appendMeanStd(delta2Frames)

        return features
    }

    // ── Mel filterbank (Slaney scale + Slaney normalization, matches librosa) ─

    private fun buildMelFilterbank(): Array<FloatArray> {
        val fMin = 0.0
        val fMax = SAMPLE_RATE / 2.0

        // n_mels + 2 mel points linearly spaced in Slaney mel space
        val melMin = hzToMelSlaney(fMin)
        val melMax = hzToMelSlaney(fMax)
        val melPts = DoubleArray(NUM_FILTERS + 2) { i ->
            melMin + i.toDouble() * (melMax - melMin) / (NUM_FILTERS + 1)
        }

        // Back to Hz
        val hzPts = DoubleArray(NUM_FILTERS + 2) { i -> melToHzSlaney(melPts[i]) }

        // FFT bin centre frequencies
        val freqBins = DoubleArray(FFT_SIZE / 2 + 1) { k ->
            k.toDouble() * SAMPLE_RATE / FFT_SIZE.toDouble()
        }

        return Array(NUM_FILTERS) { m ->
            // Slaney normalization: 2 / (hz[m+2] - hz[m])
            val norm = (2.0 / (hzPts[m + 2] - hzPts[m])).toFloat()
            FloatArray(FFT_SIZE / 2 + 1) { k ->
                val f = freqBins[k]
                when {
                    f < hzPts[m] || f > hzPts[m + 2] -> 0f
                    f <= hzPts[m + 1] -> {
                        val d = hzPts[m + 1] - hzPts[m]
                        if (d > 0.0) ((f - hzPts[m]) / d * norm).toFloat() else 0f
                    }
                    else -> {
                        val d = hzPts[m + 2] - hzPts[m + 1]
                        if (d > 0.0) ((hzPts[m + 2] - f) / d * norm).toFloat() else 0f
                    }
                }
            }
        }
    }

    /** Slaney mel scale (librosa default, htk=False). */
    private fun hzToMelSlaney(hz: Double): Double {
        val fSp       = 200.0 / 3.0
        val minLogHz  = 1000.0
        val minLogMel = minLogHz / fSp
        val logStep   = ln(6.4) / 27.0
        return if (hz < minLogHz) hz / fSp
        else minLogMel + ln(hz / minLogHz) / logStep
    }

    private fun melToHzSlaney(mel: Double): Double {
        val fSp       = 200.0 / 3.0
        val minLogHz  = 1000.0
        val minLogMel = minLogHz / fSp
        val logStep   = ln(6.4) / 27.0
        return if (mel < minLogMel) fSp * mel
        else minLogHz * exp(logStep * (mel - minLogMel))
    }

    // ── Delta computation  (matches librosa.feature.delta width=9) ────────────

    private fun computeDelta(frames: Array<FloatArray>): Array<FloatArray> {
        val n     = frames.size
        val nCoef = frames[0].size
        // width=9 → n goes from 1 to 4  → denom = 2*(1²+2²+3²+4²) = 2*30 = 60
        val denom = (2 * (1..DELTA_N).sumOf { it * it }).toFloat()
        return Array(n) { t ->
            FloatArray(nCoef) { c ->
                var num = 0f
                for (k in 1..DELTA_N) {
                    val fwd = frames[minOf(t + k, n - 1)][c]
                    val bwd = frames[maxOf(t - k, 0)][c]
                    num += k * (fwd - bwd)
                }
                num / denom
            }
        }
    }

    // ── Normalisation & inference ─────────────────────────────────────────────

    private fun applyScaler(features: FloatArray): FloatArray {
        val (mean, scale) = scalerParams
        return FloatArray(features.size) { i ->
            (features[i] - mean[i]) / scale[i].coerceAtLeast(1e-10f)
        }
    }

    private fun runInference(features: FloatArray): ClassificationResult {
        val inputBuf = ByteBuffer.allocateDirect(4 * FEATURE_DIM).order(ByteOrder.nativeOrder())
        features.forEach { inputBuf.putFloat(it) }
        inputBuf.rewind()

        val outputBuf = Array(1) { FloatArray(labels.size) }
        interpreter.run(inputBuf, outputBuf)

        val probs  = outputBuf[0]
        val maxIdx = probs.indices.maxByOrNull { probs[it] } ?: 0
        return ClassificationResult(label = labels[maxIdx], confidence = probs[maxIdx])
    }

    // ── In-place Cooley-Tukey FFT ─────────────────────────────────────────────

    private fun fft(real: DoubleArray, imag: DoubleArray, n: Int) {
        var j = 0
        for (i in 1 until n) {
            var bit = n ushr 1
            while (j and bit != 0) { j = j xor bit; bit = bit ushr 1 }
            j = j xor bit
            if (i < j) {
                real[i] = real[j].also { real[j] = real[i] }
                imag[i] = imag[j].also { imag[j] = imag[i] }
            }
        }
        var len = 2
        while (len <= n) {
            val half = len ushr 1
            val ang  = -2.0 * PI / len
            val wRe  = cos(ang)
            val wIm  = sin(ang)
            var i = 0
            while (i < n) {
                var uRe = 1.0; var uIm = 0.0
                for (jj in 0 until half) {
                    val eRe = real[i + jj];             val eIm = imag[i + jj]
                    val oRe = real[i + jj + half] * uRe - imag[i + jj + half] * uIm
                    val oIm = real[i + jj + half] * uIm + imag[i + jj + half] * uRe
                    real[i + jj]        = eRe + oRe;   imag[i + jj]        = eIm + oIm
                    real[i + jj + half] = eRe - oRe;   imag[i + jj + half] = eIm - oIm
                    val nRe = uRe * wRe - uIm * wIm
                    uIm     = uRe * wIm + uIm * wRe
                    uRe     = nRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
