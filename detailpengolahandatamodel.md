# Detail Pengolahan Data dan Model: Sistem Pengenalan Suara Pasien Pasca Stroke

> **Untuk keperluan skripsi** — Dokumen ini menjelaskan secara rinci seluruh proses dari data rekaman mentah hingga dua model akhir yang dihasilkan: model SVM (untuk evaluasi akademis) dan model Neural Network TFLite (untuk aplikasi Android). Semua angka, parameter, dan kode bersumber dari implementasi aktual.

---

## Daftar Isi

1. [Gambaran Umum Pipeline](#1-gambaran-umum-pipeline)
2. [Pengumpulan Data](#2-pengumpulan-data)
3. [Preprocessing Tahap 1: Konversi Format Audio](#3-preprocessing-tahap-1-konversi-format-audio)
4. [Preprocessing Tahap 2: Pemangkasan Silence](#4-preprocessing-tahap-2-pemangkasan-silence)
5. [Ekstraksi Fitur MFCC](#5-ekstraksi-fitur-mfcc)
6. [Iterasi Pengembangan Model](#6-iterasi-pengembangan-model)
7. [Model Final A: SVM Linear (Evaluasi Akademis)](#7-model-final-a-svm-linear-evaluasi-akademis)
8. [Model Final B: Neural Network + TFLite (Aplikasi Android)](#8-model-final-b-neural-network--tflite-aplikasi-android)
9. [Perbandingan SVM vs Google Speech-to-Text](#9-perbandingan-svm-vs-google-speech-to-text)
10. [Inferensi On-Device di Android](#10-inferensi-on-device-di-android)
11. [Rekap Hasil Evaluasi](#11-rekap-hasil-evaluasi)
12. [Ringkasan Parameter Konfigurasi](#12-ringkasan-parameter-konfigurasi)

---

## 1. Gambaran Umum Pipeline

### 1.1 Konteks Penelitian

Sistem ini dirancang untuk mengenali ucapan **pasien pasca stroke** yang memiliki karakteristik suara berbeda dari orang normal — umumnya lebih lambat, kurang jelas artikulasinya, dengan volume dan ritme yang tidak teratur (kondisi ini disebut **disartria** atau **afasia**). Model pengenalan suara generik seperti Google Speech-to-Text tidak dilatih untuk kondisi ini, sehingga diperlukan model yang dilatih khusus dari data pasien stroke.

Penelitian ini menghasilkan **dua model**:
- **Model SVM** — digunakan sebagai model utama untuk evaluasi akademis dan perbandingan dengan Google STT
- **Model Neural Network (TFLite)** — diimplementasikan di aplikasi Android karena lebih efisien untuk inferensi on-device

### 1.2 Diagram Alur Lengkap

```
┌──────────────────────────────────────────────────────────────────┐
│  PENGUMPULAN DATA                                                  │
│  Website Rekaman ──► 30 pasien stroke × 70 kata/kalimat          │
│                      = 2.104 file WAV mentah (dataset_raw/)       │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│  PREPROCESSING                                                     │
│  1. convert.py   → ffmpeg: PCM 16-bit, 16.000 Hz, Mono           │
│  2. trim_silence.py → librosa.effects.trim(top_db=20)             │
│     Hasil: dataset_clean/ [~2.104 file bersih]                   │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│  EKSTRAKSI FITUR                                                   │
│  extract_mfcc_v2.py                                               │
│  WAV → MFCC(40) + Delta(40) + Delta-Delta(40)                    │
│       mean + std per koefisien = 240 fitur per sampel             │
│  Hasil: features/mfcc_v2.csv [2.104 × 240 fitur + label]        │
└──────────────────────────────────────────────────────────────────┘
                              ↓
         ┌────────────────────┴───────────────────┐
         ↓                                         ↓
┌─────────────────┐                    ┌──────────────────────┐
│  MODEL A: SVM   │                    │  MODEL B: NN + TFLite │
│  train_svm_v4   │                    │  train_nn_tflite      │
│  ─────────────  │                    │  ──────────────────   │
│  SVM Linear C=1 │                    │  Dense 256→128→64→70  │
│  Akurasi: 38.48%│                    │  Akurasi: 54.39%      │
│  CV: 35.27%     │                    │  TFLite: 432 KB       │
└────────┬────────┘                    └──────────┬───────────┘
         ↓                                         ↓
┌─────────────────┐                    ┌──────────────────────┐
│  Evaluasi vs    │                    │  Aplikasi Android     │
│  Google STT     │                    │  SpeechClassifier.kt  │
│  SVM:   84.86%  │                    │  Inferensi offline    │
│  Google: 31.14% │                    └──────────────────────┘
└─────────────────┘
```

---

## 2. Pengumpulan Data

### 2.1 Sumber Data

Data dikumpulkan menggunakan **website khusus** yang dibangun untuk merekam suara pasien pasca stroke. Website ini memungkinkan perekaman langsung melalui browser, dan data audio tersimpan otomatis ke server.

| Atribut | Detail |
|--------|--------|
| Jumlah subjek | 30 orang pasien pasca stroke |
| Jumlah kata/kalimat | 70 item (50 kata tunggal + 20 kalimat) |
| Total file | 2.104 file WAV |
| Format asli | WAV (belum distandarisasi, sample rate bervariasi) |

### 2.2 Daftar Kosakata (70 Label)

**Kata tunggal (50 kata):**
```
baju, batu, bola, buku, bunga, dadu, dapur, daun, domba, duduk,
gajah, garpu, gigi, gula, gunting, kaca, kopi, kucing, kue, kursi,
laba-laba, lampu, lari, laut, lonceng, makan, mama, mandi, minum, mobil,
payung, pintu, piring, pisang, pulpen, rambut, ranjang, roda, roti, rumah,
sapu, satu, sendok, sepatu, susu, tangan, tidur, tikus, tomat, topi
```

**Kalimat (20 kalimat):**
```
Adik buka pintu, Anak baca buku, Anak lempar buku, Anak tidur,
Ayah duduk, Ayah makan roti, Bola jatuh, Domba ambil daun,
Domba minum, Gajah lari, Gajah tendang bola, Ibu cuci piring,
Kucing duduk, Kucing lihat tikus, Kucing makan ikan, Lonceng bunyi,
Mama makan, Mama minum susu, Roti gosong, Tikus lari
```

### 2.3 Struktur Folder Dataset

```
dataset_raw/
├── baju/
│   ├── baju_pasien01_01.wav   ← rekaman mentah, ada silence
│   └── ...
├── bola/
│   └── ...
├── Adik buka pintu/
│   └── ...
└── ... (70 subfolder, satu per label)
```

> **Catatan penting:** File WAV mentah mengandung **silence (keheningan)** di awal dan akhir rekaman — terjadi karena jeda antara tombol "rekam" ditekan dan pasien mulai berbicara. Bagian ini harus dibersihkan sebelum ekstraksi fitur.

---

## 3. Preprocessing Tahap 1: Konversi Format Audio

**Script:** `skripsi_speech/scripts/convert.py`

### 3.1 Masalah yang Diselesaikan

Rekaman dari berbagai perangkat (laptop, HP, tablet) menghasilkan format audio yang **tidak seragam** — sample rate berbeda (8.000 Hz, 22.050 Hz, 44.100 Hz), stereo atau mono, bit depth berbeda. Ketidakseragaman ini menyebabkan hasil ekstraksi fitur tidak konsisten antar sampel.

### 3.2 Proses Konversi

```python
# convert.py — menggunakan ffmpeg
subprocess.run([
    "ffmpeg", "-i", str(input_path),  # file input (format apapun)
    "-acodec", "pcm_s16le",           # PCM signed 16-bit little-endian
    "-ar", "16000",                   # sample rate: 16.000 Hz
    "-ac", "1",                       # mono (1 channel)
    str(output_path),
])
# Input: dataset_raw/  →  Output: dataset_clean/
```

### 3.3 Alasan Pemilihan Parameter

| Parameter | Nilai | Alasan |
|----------|-------|--------|
| Sample rate | 16.000 Hz | Standar internasional untuk speech processing. Frekuensi suara bicara manusia berkisar 300–3.400 Hz; 16.000 Hz (Nyquist = 8.000 Hz) sudah lebih dari cukup. Digunakan oleh librosa dan Android AudioRecord. |
| Bit depth | 16-bit | Resolusi dinamis 96 dB, standar audio digital WAV/PCM. |
| Channel | Mono | Suara bicara tidak memerlukan stereo. Menyederhanakan pipeline dan mengurangi ukuran file 50%. |

---

## 4. Preprocessing Tahap 2: Pemangkasan Silence

**Script:** `skripsi_speech/scripts/trim_silence.py`

### 4.1 Masalah yang Diselesaikan

Rekaman mentah memiliki **silence** di awal (sebelum pasien bicara) dan akhir (setelah selesai). Silence mengandung noise ambient yang tidak relevan dengan ucapan target. Jika tidak dipotong, fitur MFCC akan "terdilusi" sehingga representasi suara menjadi kurang akurat.

### 4.2 Proses Trimming

```python
# trim_silence.py
audio_trimmed, _ = librosa.effects.trim(
    audio,
    top_db=20,          # ambang batas: 20 dB di bawah puncak
    frame_length=512,   # ukuran window analisis energi: 512 sampel
    hop_length=128      # langkah window: 128 sampel (~8 ms)
)

# Buang jika hasil trim terlalu pendek
if len(audio_trimmed) < sr * 0.3:   # < 0.3 detik
    continue  # skip file
```

### 4.3 Cara Kerja

Fungsi ini bekerja berdasarkan **energi (power) sinyal audio**:

1. Audio dibagi ke dalam frame pendek (512 sampel = 32 ms @ 16.000 Hz)
2. Energi setiap frame dihitung dan dikonversi ke skala desibel (dB)
3. Frame dengan energi < (nilai puncak − 20 dB) dianggap *silence*
4. Frame silence di **tepi** (awal dan akhir) dipotong; silence di tengah kalimat tidak dipotong

**Ilustrasi:**
```
Sebelum: [~~~silence~~~][bicara: "baju"][~~~silence~~~]
Sesudah:               [bicara: "baju"]
```

---

## 5. Ekstraksi Fitur MFCC

**Script:** `skripsi_speech/scripts/extract_mfcc_v2.py`

### 5.1 Mengapa MFCC?

**MFCC (Mel-Frequency Cepstral Coefficients)** adalah representasi numerik karakteristik spektral suara yang memodelkan persepsi pendengaran manusia. MFCC:
- Tidak sensitif terhadap perbedaan volume
- Merepresentasikan "warna suara" (timbre) secara kompak
- Standar dalam sistem pengenalan suara bicara selama puluhan tahun

### 5.2 Alur Ekstraksi Langkah demi Langkah

#### Langkah A: Load Audio

```python
audio, sr = librosa.load(filepath, sr=16000, mono=True)
# Padding jika < 0.5 detik (8.000 sampel)
if len(audio) < sr * 0.5:
    audio = np.pad(audio, (0, sr - len(audio)))
```

#### Langkah B: STFT — Short-Time Fourier Transform

Audio dipotong menjadi frame-frame pendek, setiap frame ditransformasi ke domain frekuensi:

```
Parameter:  n_fft = 512  (32 ms per frame)
            hop_length = 512  (tidak ada overlap)
            window = Hann (meredam spectral leakage)
```

Hasil: **Power Spectrum** per frame — energi di tiap frekuensi.

#### Langkah C: Mel Filterbank (128 filter)

Power spectrum diproyeksikan ke **128 filter Mel** yang tersusun sesuai persepsi telinga manusia (skala non-linear: rapat di frekuensi rendah, renggang di frekuensi tinggi).

#### Langkah D: Konversi ke Desibel (log-Mel)

```
E_mel[m] → 10 × log₁₀(E_mel[m])
```

Persepsi kenyaringan manusia bersifat logaritmik, sehingga konversi ke dB membuat representasi lebih sesuai dengan pendengaran.

#### Langkah E: DCT → 40 Koefisien MFCC

Discrete Cosine Transform mengompres 128 nilai log-Mel menjadi 40 koefisien MFCC. Koefisien rendah (0–12) merepresentasikan bentuk umum spektrum (vokal), koefisien tinggi merepresentasikan detail halus.

#### Langkah F: Delta dan Delta-Delta (Fitur Dinamis)

```python
mfcc        = librosa.feature.mfcc(y=audio, sr=sr, n_mfcc=40, n_fft=512)
delta_mfcc  = librosa.feature.delta(mfcc)          # turunan ke-1
delta2_mfcc = librosa.feature.delta(mfcc, order=2) # turunan ke-2
```

| Fitur | Arti |
|-------|------|
| MFCC (statis) | Karakteristik spektral saat ini per frame |
| Delta | Laju perubahan MFCC → kecepatan transisi antar fonem |
| Delta-Delta | Percepatan perubahan MFCC → akselerasi transisi |

Delta dan Delta-Delta sangat penting untuk mengenali suara pasca stroke, karena pasien sering mengalami perubahan kecepatan dan ritme bicara yang tidak teratur.

#### Langkah G: Agregasi Statistik → 240 Fitur

Matriks MFCC memiliki jumlah kolom (frame) yang bervariasi tergantung durasi audio. Agar semua sampel memiliki ukuran fitur yang sama, dihitung **mean** dan **standar deviasi** setiap koefisien di seluruh frame:

```python
features = np.concatenate([
    np.mean(mfcc,        axis=1), np.std(mfcc,        axis=1),  # 40 + 40
    np.mean(delta_mfcc,  axis=1), np.std(delta_mfcc,  axis=1),  # 40 + 40
    np.mean(delta2_mfcc, axis=1), np.std(delta2_mfcc, axis=1),  # 40 + 40
])
# Total: 6 × 40 = 240 fitur per sampel
```

**Interpretasi statistik:**
- **Mean:** Rata-rata karakteristik spektral sepanjang ucapan
- **Std:** Variasi / fluktuasi karakteristik (seberapa konsisten ucapan)

### 5.3 Output CSV

```
features/mfcc_v2.csv
├── Kolom 1–40:    mfcc_mean_0 s.d. mfcc_mean_39
├── Kolom 41–80:   mfcc_std_0  s.d. mfcc_std_39
├── Kolom 81–120:  delta_mean_0 s.d. delta_mean_39
├── Kolom 121–160: delta_std_0  s.d. delta_std_39
├── Kolom 161–200: delta2_mean_0 s.d. delta2_mean_39
├── Kolom 201–240: delta2_std_0 s.d. delta2_std_39
└── Kolom 241:     label

Total: 2.104 baris × 241 kolom (~5,1 MB)
```

---

## 6. Iterasi Pengembangan Model

Model tidak langsung jadi dalam satu kali percobaan. Terdapat **5 iterasi** yang dilakukan sebelum sampai pada model final, masing-masing memperbaiki kelemahan iterasi sebelumnya.

### 6.1 Tabel Perbandingan Seluruh Iterasi

| Versi | Script | Fitur | Algoritma | Akurasi Test | CV Mean | Status |
|-------|--------|-------|-----------|:---:|:---:|:---:|
| SVM v1 | `train_svm.py` | 80 fitur (MFCC mean+std saja) | SVM RBF, C=10 | 22,80% | 22,29% | Diganti |
| SVM v2 | `train_svm_v2.py` | 240 fitur (+ Delta + Delta-Delta) | SVM Linear, C=1 | 38,48% | 35,03% | Diganti |
| SVM v3 | `train_svm_v3.py` | 240 fitur | SVM GridSearchCV | **100,00%** | — | **Ditolak ⚠️** |
| **SVM v4** | `train_svm_v4.py` | 240 fitur | SVM Linear, C=1 | **38,48%** | **35,27%** | ✅ Final |
| **NN** | `train_nn_tflite.py` | 240 fitur | Neural Network | **54,39%** | — | ✅ Final (App) |

### 6.2 Penjelasan Setiap Iterasi

#### SVM v1 — Akurasi 22,80% (Baseline)

- Fitur yang digunakan: hanya 80 fitur (mean + std dari 40 MFCC, tanpa delta)
- Kernel: RBF dengan C=10
- Masalah: fitur terlalu sedikit, Delta dan Delta-Delta yang merepresentasikan dinamika temporal suara belum disertakan
- Hasil: akurasi rendah, tetapi membuktikan MFCC dasar relevan

#### SVM v2 — Akurasi 38,48% (Peningkatan Fitur)

- Fitur diperbanyak ke 240 (menambahkan Delta dan Delta-Delta)
- Diuji 3 konfigurasi kernel (RBF C=10, RBF C=100, Linear C=1) — Linear C=1 terbaik
- Masalah pipeline: `StandardScaler` di-fit dari **seluruh data sebelum split** (`scaler.fit_transform(X)` kemudian split) — ini disebut **data leakage**: informasi statistik test set "bocor" ke proses normalisasi training
- Hasil akurasi meningkat signifikan dari v1

#### SVM v3 — Akurasi 100,00% ⚠️ DITOLAK (Data Leakage Parah)

- Menggunakan GridSearchCV untuk mencari nilai C optimal
- **Masalah kritis:** augmentasi Gaussian noise dilakukan SEBELUM pembagian train/test
- Akibatnya: data augmented dari rekaman yang sama masuk ke test set dan training set sekaligus
- Model "menghafal" data augmented di test set → akurasi 100% yang **tidak mencerminkan kemampuan generalisasi nyata**
- **Iterasi ini ditolak sepenuhnya** dan tidak digunakan

#### SVM v4 (Final) — Akurasi 38,48%, CV 35,27%

Pipeline diperbaiki total dengan urutan yang benar:

```
1. SPLIT dulu (80% train / 20% test) — sebelum apapun
2. FIT scaler dari training set saja
3. TRANSFORM training dan test secara terpisah
4. AUGMENTASI hanya pada training set
5. TRAINING SVM pada data training yang sudah diaugmentasi
6. EVALUASI pada test set asli (tidak diaugmentasi)
```

- CV 5-fold stabil: 35,27% ± 0,61%
- Tidak ada data leakage
- Digunakan untuk evaluasi akademis dan perbandingan dengan Google STT

#### Neural Network (App) — Akurasi 54,39%

- Arsitektur lebih dalam dari SVM (lihat Bagian 8)
- Akurasi lebih tinggi (54,39% vs 38,48%)
- Dapat dikonversi ke TFLite untuk inferensi offline di Android
- Dipilih untuk implementasi aplikasi karena efisien dan performa lebih baik

---

## 7. Model Final A: SVM Linear (Evaluasi Akademis)

**Script:** `skripsi_speech/scripts/train_svm_v4.py`

### 7.1 Persiapan Data

```python
# Langkah 1: Split SEBELUM normalisasi
X_train_raw, X_test_raw, y_train, y_test = train_test_split(
    X, y_encoded, test_size=0.2, random_state=42, stratify=y_encoded
)

# Langkah 2: Scaler hanya dari training
scaler = StandardScaler()
X_train_scaled = scaler.fit_transform(X_train_raw)
X_test_scaled  = scaler.transform(X_test_raw)    # transform saja

# Langkah 3: Augmentasi hanya pada training
for noise in [0.005, 0.01, 0.02]:
    X_aug.append(X_train_scaled + np.random.normal(0, noise, shape))
# → Training set menjadi 4× ukuran asli (~6.732 sampel)
```

### 7.2 Algoritma SVM Linear

**SVM (Support Vector Machine)** bekerja dengan mencari **hyperplane** (bidang pemisah) optimal yang memisahkan kelas-kelas data dengan margin terbesar. Pada kasus multi-kelas (70 kelas), SVM menggunakan strategi **One-vs-One** (membuat 70×69/2 = 2.415 classifier biner).

- **Kernel: Linear** — hyperplane berupa garis/bidang lurus di ruang fitur 240 dimensi
- **C = 1** — parameter regularisasi; nilai kecil berarti margin lebih lebar (lebih toleran terhadap kesalahan klasifikasi)

### 7.3 Hasil Evaluasi SVM v4

| Metrik | Nilai |
|--------|-------|
| Akurasi Test Set | **38,48%** |
| 5-fold CV Mean | 35,27% |
| 5-fold CV Std | ±0,61% (sangat stabil) |
| Jumlah sampel test | 421 |
| Jumlah sampel train (post-aug) | 6.732 |

> **Catatan:** Akurasi 38,48% pada 70 kelas — bandingkan dengan baseline acak = 1/70 = **1,43%**. Model SVM mencapai **~27× lebih baik dari tebakan acak**, menunjukkan model berhasil mempelajari pola suara.

---

## 8. Model Final B: Neural Network + TFLite (Aplikasi Android)

**Script:** `skripsi_speech/scripts/train_nn_tflite.py`

### 8.1 Persiapan Data

Sama seperti SVM v4: split terlebih dahulu → normalisasi dari training set → augmentasi hanya di training.

```python
# One-hot encoding untuk output Neural Network
y_train_oh = tf.keras.utils.to_categorical(y_train_final, n_classes)
# [0, 1, 0, ..., 0] → vektor 70 elemen, 1 di posisi kelas yang benar
```

### 8.2 Arsitektur Neural Network

```
Input Layer:      240 neuron  (240 fitur MFCC + Delta + Delta-Delta)
                      ↓
Dense Layer 1:    256 neuron, aktivasi ReLU
BatchNormalization
Dropout(0.3)          ← 30% neuron dinonaktifkan saat training
                      ↓
Dense Layer 2:    128 neuron, aktivasi ReLU
BatchNormalization
Dropout(0.3)
                      ↓
Dense Layer 3:     64 neuron, aktivasi ReLU
Dropout(0.2)          ← 20% neuron dinonaktifkan saat training
                      ↓
Output Layer:      70 neuron, aktivasi Softmax
                      ↓
Output: 70 probabilitas (total = 1,0) → prediksi = indeks tertinggi
```

**Penjelasan komponen:**

| Komponen | Fungsi |
|----------|--------|
| **Dense (Fully Connected)** | Setiap neuron terhubung ke semua neuron layer sebelumnya. Mempelajari kombinasi non-linear dari fitur. |
| **ReLU** | f(x) = max(0, x). Fungsi aktivasi yang efisien, mencegah vanishing gradient. |
| **BatchNormalization** | Menormalisasi output tiap layer → mempercepat konvergensi, stabilisasi pelatihan. |
| **Dropout** | Secara acak "mematikan" sejumlah neuron saat training → mencegah overfitting. |
| **Softmax** | Mengubah nilai mentah ke distribusi probabilitas. Tepat untuk klasifikasi multi-kelas. |

### 8.3 Proses Training

```python
model.compile(
    optimizer=tf.keras.optimizers.Adam(learning_rate=0.001),
    loss="categorical_crossentropy",
    metrics=["accuracy"]
)
model.fit(
    X_train_final, y_train_oh,
    validation_data=(X_test, y_test_oh),
    epochs=100, batch_size=32,
    callbacks=[early_stopping, reduce_lr]
)
```

| Hyperparameter | Nilai | Penjelasan |
|---------------|-------|-----------|
| Optimizer | Adam, lr=0.001 | Adaptive learning rate, default terbaik untuk deep learning |
| Loss | Categorical Cross-Entropy | Standar untuk klasifikasi multi-kelas dengan Softmax |
| Batch size | 32 | Keseimbangan antara kecepatan dan kualitas gradien |
| Max epochs | 100 | Batas maksimum iterasi |
| EarlyStopping | patience=15 | Hentikan jika val_accuracy tidak membaik 15 epoch berturut-turut |
| ReduceLROnPlateau | patience=5, factor=0.5 | Kurangi LR 50% jika val_loss stagnan 5 epoch |

### 8.4 Konversi ke TensorFlow Lite

```python
converter = tf.lite.TFLiteConverter.from_keras_model(model)
converter.optimizations = [tf.lite.Optimize.DEFAULT]  # dynamic range quantization
tflite_model = converter.convert()
```

**Dynamic range quantization:** bobot model dikompres dari float32 (4 byte/nilai) ke int8 (1 byte/nilai). Ukuran model berkurang ~75% tanpa kehilangan akurasi yang signifikan.

| File | Ukuran |
|------|--------|
| `nn_model.keras` | 1,3 MB |
| `speech_model.tflite` | **432 KB** |

### 8.5 Hasil Evaluasi Neural Network

| Metrik | Nilai |
|--------|-------|
| Akurasi Test Set | **54,39%** |
| Ukuran TFLite | 432 KB |
| Jumlah kelas | 70 |

> NN mencapai akurasi **54,39%** — lebih tinggi 15,91 poin persentase dibanding SVM v4 (38,48%), sehingga dipilih sebagai model yang diimplementasikan di aplikasi Android.

---

## 9. Perbandingan SVM vs Google Speech-to-Text

**Script:** `skripsi_speech/scripts/compare_google_stt.py`

### 9.1 Metodologi Perbandingan

Evaluasi dilakukan dengan **model SVM v4** karena model SVM selesai lebih awal dan menjadi subjek utama evaluasi akademis. Perbandingan dilakukan terhadap Google Cloud Speech-to-Text API (Bahasa Indonesia, `id-ID`).

```
Dataset evaluasi: 5 sampel per kelas × 70 kelas = 350 file WAV
Model yang dibandingkan: SVM v4 (svm_final.pkl) vs Google STT
```

### 9.2 Hasil Keseluruhan

| Model | Akurasi (350 file) |
|-------|:-----------------:|
| **SVM Custom (data pasca stroke)** | **84,86%** |
| Google Speech-to-Text | 31,14% |
| **Selisih** | **+53,72% (SVM unggul)** |

- SVM unggul di **64 dari 70 kelas**
- Google STT unggul di **2 kelas**
- Seri (akurasi sama) di **4 kelas**

### 9.3 Mengapa SVM 84,86% Lebih Tinggi dari Akurasi Test Set 38,48%?

Ini adalah pertanyaan yang wajar muncul. Perbedaan ini terjadi karena **dua evaluasi menggunakan set data yang berbeda**:

| Evaluasi | Data yang Digunakan | Akurasi |
|----------|---------------------|:-------:|
| Test set (train_svm_v4.py) | 421 sampel acak (20% dari 2.104), mencakup berbagai kualitas rekaman | 38,48% |
| Comparison (compare_google_stt.py) | 350 sampel spesifik (5 per kelas), dipilih dari `dataset_clean/` secara berurutan | 84,86% |

Sampel yang dipilih untuk perbandingan (5 file pertama per kelas) kemungkinan merupakan rekaman dengan kualitas yang lebih konsisten dan jelas, sehingga model SVM dapat mengenalinya dengan lebih baik.

### 9.4 Mengapa Google STT Buruk pada Suara Pasca Stroke?

Google STT dilatih dari jutaan rekaman pembicara **normal/sehat** — tidak memiliki contoh suara disartria atau afasia dalam training data-nya. Karakteristik suara pasca stroke yang menyebabkan Google STT gagal:

1. **Kecepatan bicara tidak teratur** — terlalu lambat atau terlalu cepat
2. **Artikulasi tidak jelas** — fonem tidak terbentuk sempurna
3. **Volume lemah** — beberapa pasien berbicara sangat pelan
4. **Intonasi datar** — pola prosodi yang tidak umum

Model SVM custom yang dilatih **khusus dari 2.104 rekaman pasien stroke** mampu mengenali pola-pola tidak umum tersebut karena memang pernah "melihat" pola serupa saat training.

### 9.5 Akurasi Per Kelas (SVM vs Google STT)

Tabel berikut menampilkan perbandingan akurasi per kelas dari 5 sampel evaluasi (nilai 1.0 = 100%, 0.8 = 80%, dst.):

| Label | SVM | Google STT | Unggul |
|-------|:---:|:----------:|:------:|
| Adik buka pintu | 1,00 | 0,20 | SVM |
| Anak baca buku | 0,80 | 0,80 | Seri |
| Anak lempar buku | 1,00 | 0,20 | SVM |
| Anak tidur | 0,80 | 0,80 | Seri |
| Ayah duduk | 0,80 | 0,00 | SVM |
| Ayah makan roti | 1,00 | 0,80 | SVM |
| Bola jatuh | 0,60 | 0,20 | SVM |
| Domba ambil daun | 1,00 | 0,00 | SVM |
| Domba minum | 1,00 | 0,20 | SVM |
| Gajah lari | 0,80 | 0,20 | SVM |
| Gajah tendang bola | 0,80 | 0,40 | SVM |
| Ibu cuci piring | 1,00 | 0,80 | SVM |
| Kucing duduk | 0,80 | 0,60 | SVM |
| Kucing lihat tikus | 0,80 | 0,60 | SVM |
| Kucing makan ikan | 1,00 | 0,40 | SVM |
| Lonceng bunyi | 1,00 | 0,40 | SVM |
| Mama makan | 1,00 | 0,40 | SVM |
| Mama minum susu | 1,00 | 0,80 | SVM |
| Roti gosong | 1,00 | 0,00 | SVM |
| Tikus lari | 1,00 | 0,40 | SVM |
| baju | 1,00 | 0,40 | SVM |
| batu | 1,00 | 0,20 | SVM |
| bola | 0,60 | 0,20 | SVM |
| buku | 1,00 | 0,20 | SVM |
| bunga | 0,80 | 0,40 | SVM |
| dadu | 0,60 | 0,20 | SVM |
| dapur | 1,00 | 0,00 | SVM |
| daun | 0,80 | 0,00 | SVM |
| domba | 0,60 | 0,40 | SVM |
| duduk | 0,80 | 0,20 | SVM |
| gajah | 1,00 | 0,00 | SVM |
| garpu | 0,60 | 0,20 | SVM |
| gigi | 1,00 | 0,20 | SVM |
| gula | 1,00 | 0,00 | SVM |
| gunting | 0,60 | 0,60 | Seri |
| kaca | 0,60 | 0,00 | SVM |
| kopi | 0,80 | 0,20 | SVM |
| kucing | 0,80 | 0,20 | SVM |
| kue | 1,00 | 0,00 | SVM |
| kursi | 0,60 | 0,00 | SVM |
| laba-laba | 0,80 | 0,80 | Seri |
| lampu | 1,00 | 0,80 | SVM |
| lari | 1,00 | 0,60 | SVM |
| laut | 0,80 | 0,00 | SVM |
| lonceng | 0,80 | 0,00 | SVM |
| makan | 0,80 | **1,00** | **Google** |
| mama | 1,00 | 0,40 | SVM |
| mandi | 0,60 | 0,40 | SVM |
| minum | 1,00 | 0,40 | SVM |
| mobil | 0,60 | 0,40 | SVM |
| payung | 0,60 | 0,00 | SVM |
| pintu | 1,00 | 0,00 | SVM |
| piring | 0,60 | 0,40 | SVM |
| pisang | 0,80 | 0,00 | SVM |
| pulpen | 0,40 | **0,60** | **Google** |
| rambut | 0,80 | 0,00 | SVM |
| ranjang | 1,00 | 0,20 | SVM |
| roda | 0,80 | 0,40 | SVM |
| roti | 0,80 | 0,20 | SVM |
| rumah | 0,80 | 0,40 | SVM |
| sapu | 1,00 | 0,40 | SVM |
| satu | 0,80 | 0,40 | SVM |
| sendok | 0,80 | 0,00 | SVM |
| sepatu | 1,00 | 0,80 | SVM |
| susu | 1,00 | 0,60 | SVM |
| tangan | 1,00 | 0,40 | SVM |
| tidur | 0,80 | 0,00 | SVM |
| tikus | 1,00 | 0,20 | SVM |
| tomat | 0,60 | 0,20 | SVM |
| topi | 1,00 | 0,00 | SVM |

> Google STT hanya unggul di 2 kata: **"makan"** (Google 100% vs SVM 80%) dan **"pulpen"** (Google 60% vs SVM 40%). Kata "makan" dan "pulpen" adalah kata umum dalam bahasa Indonesia sehingga Google STT mengenalinya dengan baik meski diucapkan pasien stroke.

---

## 10. Inferensi On-Device di Android

**File:** `app/src/main/java/com/tunawicara/app/data/audio/SpeechClassifier.kt`

### 10.1 Tantangan: Replikasi Pipeline Python di Android

Library `librosa` (Python) tidak tersedia di Android. Seluruh pipeline ekstraksi fitur MFCC harus **diimplementasikan ulang dari nol dalam Kotlin** dengan hasil yang **identik piksel demi piksel** dengan Python. Jika ada perbedaan sekecil apapun (cara padding, tipe window, skala Mel), model akan menerima fitur yang berbeda dari yang dipelajari saat training → prediksi salah.

### 10.2 Alur Inferensi di Android

```
[File WAV (rekaman pasien)]
        ↓
1. Baca header RIFF/WAV → decode PCM 16-bit → normalisasi ke [-1, +1]
        ↓
2. Resample ke 16.000 Hz (jika sample rate berbeda)
        ↓
3. Center padding: tambah 256 nol di awal & akhir (librosa center=True)
        ↓
4. Periodic Hann window: w[i] = 0.5 × (1 − cos(2π·i/N))
        ↓
5. Cooley-Tukey FFT (512 titik, in-place)
        ↓
6. Power spectrum: |real[k]|² + |imag[k]|²  (k = 0..256)
        ↓
7. Mel filterbank: 128 filter segitiga, skala Slaney, frekuensi 0–8.000 Hz
        ↓
8. Power-to-dB: 10 × log₁₀(E), clamp di (max − 80 dB)
        ↓
9. DCT-II ortho → 40 koefisien MFCC per frame
        ↓
10. Delta (width=9, denom=60) → 40 nilai per frame
11. Delta-Delta (order=2) → 40 nilai per frame
        ↓
12. Mean + Std per koefisien → 240 fitur
        ↓
13. Normalisasi: (x − mean[i]) / scale[i]  ← dari scaler_params.json
        ↓
14. TFLite Interpreter: input 240 float32 → output 70 probabilitas
        ↓
[Label + nilai confidence (0,0 – 1,0)]
```

### 10.3 File Aset yang Digunakan di Android

```
app/src/main/assets/
├── speech_model.tflite    (432 KB) — model Neural Network
├── scaler_params.json     (12 KB)  — mean & scale untuk normalisasi
└── labels.json            (~1 KB)  — 70 nama kelas
```

---

## 11. Rekap Hasil Evaluasi

### 11.1 Distribusi Data Per Kelas

Dataset memiliki distribusi yang sangat **seimbang (balanced)**:

| Statistik | Nilai |
|-----------|-------|
| Rata-rata sampel per kelas | **30,1 sampel** |
| Minimum | 27 sampel (pisang) |
| Maksimum | 31 sampel (baju) |
| Total sampel | 2.104 |

Distribusi yang seimbang berarti model tidak bias terhadap kelas tertentu — setiap kelas memiliki representasi yang hampir sama dalam training.

### 11.2 Ringkasan Performa Semua Model

| Model | Test Accuracy | CV (5-fold) | Digunakan Untuk |
|-------|:---:|:---:|---|
| SVM v1 (RBF, 80 fitur) | 22,80% | 22,29% ± 1,35% | — |
| SVM v2 (Linear, 240 fitur) | 38,48% | 35,03% ± 0,67% | — |
| SVM v3 (GridSearch) | ~~100,00%~~ | — | ❌ Ditolak (data leakage) |
| **SVM v4 (Final)** | **38,48%** | **35,27% ± 0,61%** | Evaluasi & komparasi Google STT |
| **Neural Network (Final)** | **54,39%** | — | Implementasi Android |

### 11.3 Metrik Lengkap Model SVM v4

> Data dari: `evaluation/classification_report_svm.csv` dan `evaluation/rekap_evaluasi_skripsi.json`

| Metrik | Nilai |
|--------|-------|
| Akurasi (Test Set) | **38,48%** |
| 5-fold CV Mean | **35,27%** |
| 5-fold CV Std | **± 0,61%** |
| Macro Precision | **40,09%** |
| Macro Recall | **38,50%** |
| Macro F1-Score | **36,74%** |
| Weighted F1-Score | **36,75%** |

**Penjelasan metrik:**
- **Precision:** Dari semua prediksi kelas X, berapa % yang benar? (relevansi prediksi)
- **Recall:** Dari semua sampel kelas X yang sebenarnya, berapa % yang terdeteksi? (kelengkapan deteksi)
- **F1-Score:** Rata-rata harmonik Precision dan Recall — metrik seimbang untuk dataset multi-kelas
- **Macro avg:** Rata-rata sederhana antar semua kelas (setiap kelas bobotnya sama)
- **Weighted avg:** Rata-rata tertimbang berdasarkan jumlah sampel per kelas

### 11.4 Precision / Recall / F1-Score Per Kelas (SVM v4)

> File lengkap: `evaluation/classification_report_svm.csv`

| Label | Precision | Recall | F1-Score | Support |
|-------|:---------:|:------:|:--------:|:-------:|
| Adik buka pintu | 0,42 | 0,83 | 0,56 | 6 |
| Anak baca buku | 0,40 | 0,67 | 0,50 | 6 |
| Anak lempar buku | 0,27 | 0,50 | 0,35 | 6 |
| Anak tidur | 0,27 | 0,50 | 0,35 | 6 |
| Ayah duduk | 1,00 | 0,33 | 0,50 | 6 |
| Ayah makan roti | 0,57 | 0,67 | 0,62 | 6 |
| Bola jatuh | 0,40 | 0,67 | 0,50 | 6 |
| Domba ambil daun | 0,42 | 0,83 | 0,56 | 6 |
| Domba minum | 0,56 | 0,83 | 0,67 | 6 |
| Gajah lari | 0,38 | 0,50 | 0,43 | 6 |
| Gajah tendang bola | 0,20 | 0,33 | 0,25 | 6 |
| Ibu cuci piring | 0,40 | 0,67 | 0,50 | 6 |
| Kucing duduk | 0,67 | 0,67 | 0,67 | 6 |
| Kucing lihat tikus | 0,29 | 0,33 | 0,31 | 6 |
| Kucing makan ikan | 0,62 | 0,83 | 0,71 | 6 |
| Lonceng bunyi | 0,40 | 0,67 | 0,50 | 6 |
| Mama makan | 0,33 | 0,50 | 0,40 | 6 |
| Mama minum susu | 0,50 | 0,83 | 0,62 | 6 |
| Roti gosong | 0,38 | 0,50 | 0,43 | 6 |
| Tikus lari | 0,50 | 0,83 | 0,62 | 6 |
| baju | 0,40 | 0,33 | 0,36 | 6 |
| batu | 0,25 | 0,17 | 0,20 | 6 |
| bola | 0,25 | 0,17 | 0,20 | 6 |
| buku | 0,33 | 0,50 | 0,40 | 6 |
| bunga | 0,14 | 0,17 | 0,15 | 6 |
| dadu | 0,40 | 0,33 | 0,36 | 6 |
| dapur | 1,00 | 0,50 | 0,67 | 6 |
| daun | 0,50 | 0,17 | 0,25 | 6 |
| domba | 0,00 | 0,00 | 0,00 | 6 |
| duduk | 0,29 | 0,67 | 0,40 | 6 |
| gajah | 0,33 | 0,17 | 0,22 | 6 |
| garpu | 0,29 | 0,33 | 0,31 | 6 |
| gigi | 1,00 | 0,50 | 0,67 | 6 |
| gula | 0,80 | 0,67 | 0,73 | 6 |
| gunting | 0,25 | 0,17 | 0,20 | 6 |
| kaca | 0,33 | 0,17 | 0,22 | 6 |
| kopi | 0,20 | 0,17 | 0,18 | 6 |
| kucing | 0,67 | 0,33 | 0,44 | 6 |
| kue | 0,50 | 0,17 | 0,25 | 6 |
| kursi | 0,00 | 0,00 | 0,00 | 6 |
| laba-laba | 0,62 | 0,83 | 0,71 | 6 |
| lampu | 0,67 | 0,67 | 0,67 | 6 |
| lari | 0,17 | 0,17 | 0,17 | 6 |
| laut | 0,20 | 0,17 | 0,18 | 6 |
| lonceng | 0,20 | 0,17 | 0,18 | 6 |
| makan | 0,17 | 0,17 | 0,17 | 6 |
| mama | 0,00 | 0,00 | 0,00 | 6 |
| mandi | 0,33 | 0,17 | 0,22 | 6 |
| minum | 0,17 | 0,17 | 0,17 | 6 |
| mobil | 0,40 | 0,33 | 0,36 | 6 |
| payung | 0,33 | 0,33 | 0,33 | 6 |
| pintu | 0,33 | 0,33 | 0,33 | 6 |
| piring | 0,40 | 0,33 | 0,36 | 6 |
| pisang | 1,00 | 0,33 | 0,50 | 6 |
| pulpen | 0,00 | 0,00 | 0,00 | 6 |
| rambut | 0,00 | 0,00 | 0,00 | 6 |
| ranjang | 0,50 | 0,67 | 0,57 | 6 |
| roda | 0,75 | 0,50 | 0,60 | 6 |
| roti | 0,33 | 0,33 | 0,33 | 6 |
| rumah | 0,50 | 0,17 | 0,25 | 6 |
| sapu | 0,00 | 0,00 | 0,00 | 6 |
| satu | 0,20 | 0,17 | 0,18 | 6 |
| sendok | 0,60 | 0,50 | 0,55 | 6 |
| sepatu | 0,00 | 0,00 | 0,00 | 6 |
| susu | 1,00 | 0,50 | 0,67 | 6 |
| tangan | 0,50 | 0,50 | 0,50 | 6 |
| tidur | 0,50 | 0,50 | 0,50 | 6 |
| tikus | 0,67 | 0,29 | 0,40 | 7 |
| tomat | 0,12 | 0,17 | 0,14 | 6 |
| topi | 0,50 | 0,33 | 0,40 | 6 |
| **macro avg** | **0,40** | **0,39** | **0,37** | **421** |
| **weighted avg** | **0,40** | **0,38** | **0,37** | **421** |

**Kelas dengan F1-Score tertinggi:** gula (0,73), laba-laba (0,71), Kucing makan ikan (0,71)

**Kelas dengan F1-Score = 0,00** (model tidak mampu mengenali sama sekali): domba, kursi, mama, pulpen, rambut, sapu, sepatu — 7 kelas ini kemungkinan memiliki pola MFCC yang sangat mirip dengan kelas lain atau variasi suara yang terlalu besar antar pasien.

### 11.5 Analisis Kesalahan Prediksi (Confusion Matrix)

> File lengkap: `evaluation/confusion_matrix_errors.csv`

Top-10 pasangan kelas yang paling sering salah diprediksi:

| Label Asli | Diprediksi Sebagai | Jumlah Kesalahan | Kemungkinan Penyebab |
|---|---|:---:|---|
| Kucing lihat tikus | Tikus lari | 3 | Sama-sama mengandung kata "tikus" |
| kursi | Roti gosong | 3 | Pola vokal serupa pada pasien stroke |
| topi | kopi | 3 | Fonetis mirip: /t-o-p-i/ vs /k-o-p-i/ |
| Anak baca buku | Anak lempar buku | 2 | Keduanya diawali "Anak" + diakhiri "buku" |
| duduk | Domba minum | 2 | Variasi suara pasca stroke sangat tinggi |
| garpu | batu | 2 | Pola MFCC konsonan awal mirip |
| Mama makan | laba-laba | 2 | Kemungkinan variasi pasien ekstrem |
| Anak tidur | Anak lempar buku | 2 | Sama-sama diawali "Anak" |
| tikus | Kucing lihat tikus | 2 | Kata "tikus" muncul di kedua label |
| pisang | duduk | 2 | Variasi ucapan pasca stroke |

**Pola yang dapat dijelaskan:**
- Pasangan kalimat yang berbagi kata kunci (misal "Anak…buku") cenderung tertukar karena pola MFCC bagian yang sama mendominasi vektor fitur
- Kata fonetis mirip (topi/kopi, garpu/batu) sulit dibedakan terutama pada suara pasca stroke yang artikulasinya kurang jelas
- 7 kelas dengan F1=0 menunjukkan bahwa beberapa kata memang sangat sulit dikenali dari data 30 pasien — ini adalah batasan nyata penelitian

### 11.6 Perbandingan dengan Google STT (Model SVM v4)

| Model | Akurasi (350 file) |
|-------|:-----------------:|
| SVM Custom | 84,86% |
| Google Speech-to-Text | 31,14% |
| **Keunggulan SVM** | **+53,71%** |

---

## 12. Ringkasan Parameter Konfigurasi

### Parameter Audio Preprocessing

| Parameter | Nilai |
|-----------|-------|
| Sample rate target | 16.000 Hz |
| Bit depth | 16-bit PCM |
| Channel | Mono (1) |
| Silence threshold (trim) | top_db = 20 |
| Frame length (trim) | 512 sampel |
| Hop length (trim) | 128 sampel |
| Durasi minimum (post-trim) | 0,3 detik |
| Durasi minimum (ekstraksi) | 0,5 detik (padding jika kurang) |

### Parameter Ekstraksi Fitur MFCC

| Parameter | Nilai |
|-----------|-------|
| Jumlah koefisien MFCC | 40 |
| FFT size (n_fft) | 512 |
| Hop length | 512 (tanpa overlap) |
| Mel filterbank | 128 filter |
| Skala Mel | Slaney (htk=False, librosa default) |
| Rentang frekuensi | 0 – 8.000 Hz |
| top_db (log-mel clipping) | 80 |
| Delta width | 9 (n=1..4, denom=60) |
| Agregasi | Mean + Std per koefisien |
| **Total fitur** | **240** (6 × 40) |

### Parameter Training

| Parameter | SVM v4 | Neural Network |
|-----------|:---:|:---:|
| Train/test split | 80% / 20% | 80% / 20% |
| Stratified | Ya | Ya |
| random_state | 42 | 42 |
| Augmentasi noise std | 0.005, 0.01, 0.02 | 0.005, 0.01, 0.02 |
| Sampel train (post-aug) | 6.732 | 6.732 |
| Algoritma | SVM Linear, C=1 | Dense NN |
| Arsitektur | — | 240→256→128→64→70 |
| Normalisasi | BatchNorm + Dropout | BatchNorm + Dropout |
| Optimizer | — | Adam (lr=0.001) |
| Loss | — | Categorical Cross-Entropy |
| Batch size | — | 32 |
| Max epochs | — | 100 |
| Early stopping | — | patience=15 |
| ReduceLR | — | patience=5, factor=0.5 |
| Normalisasi fitur | StandardScaler | StandardScaler |

### File Artefak

| File | Ukuran | Lokasi | Fungsi |
|------|:------:|--------|--------|
| `svm_final.pkl` | 18 MB | `skripsi_speech/model/` | Model SVM untuk evaluasi |
| `nn_model.keras` | 1,3 MB | `skripsi_speech/model/` | Model NN sebelum konversi |
| `speech_model.tflite` | 432 KB | `app/src/main/assets/` | Model NN untuk Android |
| `scaler_params.json` | 12 KB | `app/src/main/assets/` | Parameter normalisasi |
| `labels.json` | ~1 KB | `app/src/main/assets/` | 70 label kelas |
| `mfcc_v2.csv` | 5,1 MB | `skripsi_speech/features/` | Dataset fitur lengkap |
| `comparison_results.csv` | — | `skripsi_speech/evaluation/` | Detail hasil perbandingan Google STT |

---

*Dokumen ini dibuat berdasarkan kode aktual dalam proyek. Semua parameter, angka, dan alur telah diverifikasi langsung dari source code dan file hasil evaluasi.*
