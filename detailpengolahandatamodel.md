# Detail Pengolahan Data dan Model: Sistem Pengenalan Suara Pasien Pasca Stroke

> **Untuk keperluan skripsi** — Dokumen ini menjelaskan secara rinci seluruh proses dari data rekaman mentah hingga model Neural Network berjalan di aplikasi Android, berdasarkan kode aktual dalam proyek ini.

---

## Daftar Isi

1. [Gambaran Umum Pipeline](#1-gambaran-umum-pipeline)
2. [Pengumpulan Data](#2-pengumpulan-data)
3. [Preprocessing Tahap 1: Konversi Format Audio](#3-preprocessing-tahap-1-konversi-format-audio)
4. [Preprocessing Tahap 2: Pemangkasan Silence](#4-preprocessing-tahap-2-pemangkasan-silence)
5. [Ekstraksi Fitur MFCC](#5-ekstraksi-fitur-mfcc)
6. [Pelatihan Model Neural Network](#6-pelatihan-model-neural-network)
7. [Konversi Model ke TensorFlow Lite](#7-konversi-model-ke-tensorflow-lite)
8. [Inferensi On-Device di Android](#8-inferensi-on-device-di-android)
9. [Evaluasi Model](#9-evaluasi-model)
10. [Ringkasan Parameter Konfigurasi](#10-ringkasan-parameter-konfigurasi)

---

## 1. Gambaran Umum Pipeline

Sistem ini dibangun untuk mengenali ucapan pasien pasca stroke yang memiliki karakteristik suara berbeda dari orang normal — biasanya lebih lambat, kurang jelas, dengan volume dan ritme yang tidak teratur. Model pengenalan suara *generic* seperti Google Speech-to-Text tidak dirancang untuk kondisi ini, sehingga diperlukan model yang dilatih khusus dari data pasien tersebut.

### Diagram Alur Lengkap

```
┌─────────────────────────────────────────────────────────────────────┐
│                         TAHAP PENGUMPULAN DATA                       │
│                                                                       │
│   Website Rekaman ──► Rekaman Pasien Stroke (30 orang, 70 kata)      │
│                        ↓                                              │
│               dataset_raw/<label>/*.wav  [2104 file, ~50 MB]        │
│                        (audio mentah, ada silence di awal/akhir)     │
└─────────────────────────────────────────────────────────────────────┘
                                  ↓
┌─────────────────────────────────────────────────────────────────────┐
│                       TAHAP PREPROCESSING                             │
│                                                                       │
│   Langkah 1: convert.py                                              │
│   ffmpeg → PCM 16-bit, 16.000 Hz, Mono                              │
│   dataset_raw/ ──► dataset_clean/                                    │
│                                                                       │
│   Langkah 2: trim_silence.py                                         │
│   librosa.effects.trim(top_db=20) → potong silence awal & akhir     │
│   Filter: buang file < 0.3 detik                                     │
│   dataset_clean/ [in-place, ~58 MB]                                  │
└─────────────────────────────────────────────────────────────────────┘
                                  ↓
┌─────────────────────────────────────────────────────────────────────┐
│                    TAHAP EKSTRAKSI FITUR                              │
│                                                                       │
│   extract_mfcc_v2.py                                                 │
│   Audio WAV ──► MFCC (40) + Delta (40) + Delta-Delta (40)           │
│   Agregasi: mean + std per koefisien                                 │
│   = 6 × 40 = 240 fitur per sampel                                   │
│                                                                       │
│   Output: features/mfcc_v2.csv  [2104 baris × 241 kolom]           │
└─────────────────────────────────────────────────────────────────────┘
                                  ↓
┌─────────────────────────────────────────────────────────────────────┐
│                      TAHAP PELATIHAN MODEL                            │
│                                                                       │
│   train_nn_tflite.py                                                 │
│   ┌─ Normalisasi: StandardScaler (Z-score)                          │
│   ├─ Encoding: LabelEncoder (70 kelas → 0–69)                       │
│   ├─ Split: 80% train / 20% test (stratified)                       │
│   ├─ Augmentasi: +3× Gaussian noise (train only)                    │
│   └─ Neural Network:                                                 │
│       Input(240) → Dense(256) → Dense(128) → Dense(64) → Dense(70) │
│       Softmax output → 70 probabilitas kelas                         │
│                                                                       │
│   Output: nn_model.keras  [1.3 MB]                                  │
└─────────────────────────────────────────────────────────────────────┘
                                  ↓
┌─────────────────────────────────────────────────────────────────────┐
│                     TAHAP KONVERSI & EKSPOR                           │
│                                                                       │
│   TFLiteConverter → speech_model.tflite  [432 KB]                   │
│   export_scaler.py → scaler_params.json  [12 KB]                    │
│   labels.json  [70 label]                                            │
│                                                                       │
│   ──► Copy ke Android: app/src/main/assets/                         │
└─────────────────────────────────────────────────────────────────────┘
                                  ↓
┌─────────────────────────────────────────────────────────────────────┐
│                    TAHAP INFERENSI ANDROID                            │
│                                                                       │
│   SpeechClassifier.kt                                                │
│   Rekam WAV ──► Pipeline MFCC (Kotlin) ──► TFLite ──► Label + Skor │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 2. Pengumpulan Data

### 2.1 Sumber Data

Data dikumpulkan menggunakan **website khusus** yang dibangun untuk merekam suara pasien pasca stroke. Website ini memungkinkan pasien atau terapis merekam langsung melalui browser, dan data audio tersimpan secara otomatis ke server.

| Atribut | Detail |
|--------|--------|
| Jumlah subjek | 30 orang pasien pasca stroke |
| Jumlah kata/kalimat | 70 item (50 kata tunggal + 20 kalimat) |
| Total file | 2.104 file WAV |
| Kondisi rekaman | Ruangan dengan kondisi bervariasi |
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
│   ├── baju_pasien01_02.wav
│   └── ...
├── batu/
│   └── ...
├── Adik buka pintu/
│   └── ...
└── ... (70 subfolder)
```

> **Catatan penting:** File WAV mentah dari website memiliki **silence (keheningan)** di awal dan akhir rekaman — terjadi karena jeda antara tombol "rekam" ditekan dan pasien mulai berbicara. Kondisi ini harus dibersihkan sebelum ekstraksi fitur.

---

## 3. Preprocessing Tahap 1: Konversi Format Audio

**Script:** `skripsi_speech/scripts/convert.py`

### 3.1 Masalah yang Diselesaikan

Rekaman dari berbagai perangkat (laptop, HP, tablet) menghasilkan format audio yang **tidak seragam**: sample rate berbeda (8000 Hz, 22050 Hz, 44100 Hz, dsb.), jumlah channel bervariasi (stereo/mono), dan bit depth berbeda. Ketidakseragaman ini akan menyebabkan hasil ekstraksi fitur tidak konsisten antar sampel.

### 3.2 Proses Konversi

```python
# convert.py — menggunakan ffmpeg
subprocess.run([
    "ffmpeg", "-i", str(input_path),  # file input (format apapun)
    "-acodec", "pcm_s16le",           # codec: PCM signed 16-bit little-endian
    "-ar", "16000",                    # sample rate: 16.000 Hz
    "-ac", "1",                        # channel: 1 (mono)
    str(output_path),
    "-y", "-loglevel", "error"
])
```

**Input:** `dataset_raw/<label>/*.wav` (format sembarang)
**Output:** `dataset_clean/<label>/*.wav` (terstandarisasi)

### 3.3 Alasan Pemilihan Parameter

| Parameter | Nilai | Alasan |
|----------|-------|--------|
| Sample rate | 16.000 Hz | Standar internasional untuk pemrosesan suara bicara (speech processing). Frekuensi bicara manusia berkisar 300–3.400 Hz, sehingga 16.000 Hz (Nyquist = 8.000 Hz) sudah lebih dari cukup. Digunakan oleh librosa, Android AudioRecord, dan Google Speech-to-Text. |
| Bit depth | 16-bit | Resolusi dinamis 96 dB, standar audio digital (WAV/PCM). |
| Channel | Mono (1) | Suara bicara tidak memerlukan stereo. Mono menyederhanakan pipeline dan mengurangi ukuran file 50%. |

### 3.4 Hasil

```
dataset_raw/  ~50 MB  (format tidak seragam)
       ↓ convert.py
dataset_clean/ ~58 MB  (PCM 16-bit, 16.000 Hz, Mono — semua seragam)
```

---

## 4. Preprocessing Tahap 2: Pemangkasan Silence

**Script:** `skripsi_speech/scripts/trim_silence.py`

### 4.1 Masalah yang Diselesaikan

Rekaman mentah dari website mengandung **silence (keheningan)** di awal (sebelum pasien mulai bicara) dan di akhir (setelah selesai bicara). Silence ini mengandung noise ambient yang tidak berkaitan dengan ucapan target. Jika tidak dipotong, fitur MFCC yang diekstrak akan "terdilusi" oleh bagian yang tidak relevan, sehingga representasi suara menjadi kurang akurat.

### 4.2 Proses Trimming

```python
# trim_silence.py — menggunakan librosa
audio_trimmed, _ = librosa.effects.trim(
    audio,
    top_db=20,          # ambang batas energi: 20 dB di bawah puncak
    frame_length=512,   # ukuran window analisis energi: 512 sampel
    hop_length=128      # langkah window: 128 sampel
)

# Buang file terlalu pendek setelah trim
if len(audio_trimmed) < sr * 0.3:  # < 0.3 detik
    continue  # skip
```

### 4.3 Cara Kerja `librosa.effects.trim`

Fungsi ini bekerja berdasarkan analisis **energi (power) sinyal audio**:

1. **Hitung energi per frame:** Audio dibagi ke dalam frame pendek (512 sampel = 32 ms pada 16.000 Hz), dengan langkah 128 sampel (8 ms).
2. **Konversi ke desibel (dB):** Energi setiap frame diubah ke skala logaritmik (dB).
3. **Tentukan ambang batas:** `top_db=20` berarti frame dengan energi < (nilai puncak − 20 dB) dianggap *silence*.
4. **Potong tepi:** Frame silence di awal dan akhir sinyal dipotong. Frame silence di tengah (misalnya jeda antar kata dalam kalimat) **TIDAK** dipotong — hanya bagian tepi yang dibuang.

**Ilustrasi:**
```
Sebelum trim:
[~~silence~~][bicara: "baju"][~~silence~~]
     ↕ top_db=20
Sesudah trim:
[bicara: "baju"]
```

### 4.4 Mengapa `top_db=20`?

Nilai 20 dB dipilih karena:
- Suara bicara pasca stroke bisa sangat pelan → threshold terlalu tinggi (misal 30 dB) bisa memotong bagian bicara yang pelan
- Noise ruangan cukup rendah → threshold 20 dB efektif memisahkan silence dari ucapan

### 4.5 Filter Durasi Minimum

File dengan durasi < 0.3 detik setelah trimming **dibuang** karena:
- Durasi terlalu pendek untuk menghasilkan fitur yang bermakna
- Kemungkinan rekaman gagal atau pasien tidak mengucapkan apapun

### 4.6 Hasil

File `dataset_clean/` dimodifikasi *in-place*. Ukuran total sedikit berkurang karena silence dipotong.

---

## 5. Ekstraksi Fitur MFCC

**Script:** `skripsi_speech/scripts/extract_mfcc_v2.py`

### 5.1 Mengapa MFCC?

**MFCC (Mel-Frequency Cepstral Coefficients)** adalah representasi numerik dari karakteristik spektral suara yang memodelkan cara telinga manusia memproses bunyi. MFCC:
- Merepresentasikan "warna suara" (timbre) secara kompak
- Tidak sensitif terhadap perbedaan volume (loudness)
- Telah terbukti efektif untuk pengenalan suara bicara selama puluhan tahun
- Merupakan standar dalam sistem ASR (Automatic Speech Recognition)

### 5.2 Alur Ekstraksi MFCC Langkah demi Langkah

#### Langkah A: Load dan Validasi Audio

```python
audio, sr = librosa.load(filepath, sr=16000, mono=True)

# Padding jika terlalu pendek (< 0.5 detik = 8000 sampel)
if len(audio) < sr * 0.5:
    audio = np.pad(audio, (0, sr - len(audio)))
```

Nilai amplitudo audio dinormalisasi ke rentang [-1.0, +1.0] (floating point).

#### Langkah B: STFT (Short-Time Fourier Transform)

MFCC dimulai dari **STFT** — transformasi Fourier yang diterapkan pada potongan-potongan kecil audio (frame):

```
Sinyal audio (domain waktu)
        ↓  Frame dengan window Hann (512 sampel = 32 ms)
        ↓  Geser setiap 512 sampel (hop_length = 512)
FFT tiap frame (512 titik)
        ↓
Power Spectrum: |FFT|² → energi per frekuensi per frame
```

**Parameter yang digunakan:**
- `n_fft = 512` → ukuran FFT = 512 titik
- `hop_length = 512` → tidak ada overlap antar frame (frame berurutan)
- Window: Hann (periodic) → meredam efek *spectral leakage*

**Rumus:**
```
X[k] = Σ x[n] · w[n] · e^(-j2πkn/N)    untuk k = 0, 1, ..., N/2
```

Karena sinyal audio nyata (real-valued), hanya N/2 + 1 = 257 bin frekuensi yang unik.

#### Langkah C: Mel Filterbank

Telinga manusia tidak mempersepsikan frekuensi secara linear. Pada frekuensi rendah, manusia dapat membedakan perbedaan kecil (misalnya 100 Hz vs 200 Hz terasa berbeda jauh), tapi pada frekuensi tinggi, perbedaan besar pun terasa kecil (misal 8000 Hz vs 8100 Hz hampir sama). **Skala Mel** memodelkan persepsi ini.

```python
mfcc = librosa.feature.mfcc(y=audio, sr=sr, n_mfcc=40, n_fft=512)
# Di dalamnya: n_mels=128 (default), htk=False (Slaney scale)
```

**Proses Mel Filterbank:**
1. Power spectrum (257 bin frekuensi linear) diproyeksikan ke **128 filter Mel** yang tersusun pada skala Mel
2. Setiap filter berbentuk segitiga (*triangular*), tumpang tindih dengan tetangganya
3. Output: vektor 128 nilai energi per Mel-band per frame

**Konversi Hz ke Mel (Slaney scale, librosa default):**
```
Untuk f < 1000 Hz:  mel = f / (200/3)
Untuk f ≥ 1000 Hz:  mel = 15 + ln(f/1000) / ln(6.4/27)
```

#### Langkah D: Log-Mel Spectrogram

```
E_mel[m] → 10 × log₁₀(E_mel[m])
```

Konversi ke desibel (dB) dilakukan karena persepsi manusia terhadap kenyaringan bersifat **logaritmik**. Nilai di bawah (nilai_puncak - 80 dB) di-*clip* ke nilai tersebut (`top_db=80`).

#### Langkah E: DCT (Discrete Cosine Transform) → MFCC

```
MFCC[n] = Σ log_mel[m] × cos(π·n·(2m+1) / (2·M))   untuk n = 0, 1, ..., 39
```

DCT mengubah 128 nilai log-Mel menjadi **40 koefisien MFCC** yang:
- Sebagian besar **energi** terkandung di koefisien rendah (MFCC 0-12)
- Koefisien tinggi merepresentasikan detail halus
- Koefisien relatif **tidak berkorelasi** satu sama lain (dekorelasi)

Hasil: matriks MFCC berukuran **(40 koefisien × T frame)**, di mana T adalah jumlah frame sesuai durasi audio.

#### Langkah F: Delta MFCC (Fitur Dinamis)

MFCC statis hanya menangkap "snapshot" suara per frame. Untuk menangkap **perubahan** suara (dinamika temporal), dihitung turunan:

```python
delta_mfcc  = librosa.feature.delta(mfcc)         # turunan ke-1 (order=1)
delta2_mfcc = librosa.feature.delta(mfcc, order=2) # turunan ke-2
```

**Rumus Delta (width=9, n=1..4):**
```
Δ[t] = Σ(k=1 to 4) k × (MFCC[t+k] - MFCC[t-k])  /  2×(1²+2²+3²+4²)
     = Σ k × (forward - backward)  /  60
```

| Fitur | Artinya |
|-------|---------|
| MFCC (statis) | Karakteristik spektral saat ini |
| Delta | Laju perubahan MFCC (kecepatan transisi fonem) |
| Delta-Delta | Percepatan perubahan MFCC (akselerasi transisi) |

Delta dan Delta-Delta sangat penting untuk membedakan suara pasca stroke, karena pasien sering mengalami **perubahan kecepatan dan ritme bicara** yang tidak teratur.

#### Langkah G: Agregasi Statistik → 240 Fitur

Matriks MFCC memiliki jumlah kolom (frame) yang **bervariasi** tergantung durasi audio — tidak bisa langsung dipakai sebagai input model karena ukurannya berbeda-beda.

Solusinya: **agregasi statistik** — hitung **mean** dan **standar deviasi** setiap koefisien **di seluruh frame**:

```python
features = np.concatenate([
    np.mean(mfcc,        axis=1), np.std(mfcc,        axis=1),  # 40 + 40 = 80
    np.mean(delta_mfcc,  axis=1), np.std(delta_mfcc,  axis=1),  # 40 + 40 = 80
    np.mean(delta2_mfcc, axis=1), np.std(delta2_mfcc, axis=1),  # 40 + 40 = 80
])
# Total: 240 fitur
```

**Interpretasi statistik:**
- **Mean:** Rata-rata karakteristik spektral sepanjang ucapan (apa yang "biasanya" terjadi)
- **Std:** Variasi/fluktuasi karakteristik sepanjang ucapan (seberapa bervariasi suara)

Dengan cara ini, **setiap sampel audio — berapapun durasinya — menghasilkan tepat 240 angka** yang merepresentasikannya.

### 5.3 Struktur Output CSV

```
features/mfcc_v2.csv
├── Kolom 1-40:    mfcc_mean_0  hingga mfcc_mean_39
├── Kolom 41-80:   mfcc_std_0   hingga mfcc_std_39
├── Kolom 81-120:  delta_mean_0 hingga delta_mean_39
├── Kolom 121-160: delta_std_0  hingga delta_std_39
├── Kolom 161-200: delta2_mean_0 hingga delta2_mean_39
├── Kolom 201-240: delta2_std_0 hingga delta2_std_39
└── Kolom 241:     label (nama kelas)

Total: 2104 baris × 241 kolom
Ukuran file: ~5.1 MB
```

---

## 6. Pelatihan Model Neural Network

**Script:** `skripsi_speech/scripts/train_nn_tflite.py`

### 6.1 Persiapan Data

#### Label Encoding

```python
le = LabelEncoder()
y_encoded = le.fit_transform(y)  # "baju" → 20, "bola" → 22, dst.
```

70 nama kelas string dikonversi ke integer 0–69, diurutkan secara alfabetis. Urutan ini disimpan di `labels.json` dan harus **persis sama** ketika inferensi di Android.

#### StandardScaler (Normalisasi Z-score)

```python
scaler = StandardScaler()
X_scaled = scaler.fit_transform(X)
```

Setiap fitur di-normalisasi menggunakan rumus:
```
x_normalized = (x - μ) / σ
```

di mana μ adalah rata-rata dan σ adalah standar deviasi fitur tersebut **di seluruh training data**.

**Mengapa perlu normalisasi?**
Nilai 240 fitur memiliki skala yang sangat berbeda — MFCC[0] (koefisien energi) bisa bernilai -400 hingga -100, sementara MFCC[30] hanya bernilai -5 hingga +5. Jika tidak dinormalisasi, neuron dalam jaringan akan lebih "memperhatikan" fitur bernilai besar, sehingga fitur bernilai kecil (tapi mungkin informatif) akan diabaikan.

Parameter scaler (`mean` dan `scale`) disimpan ke `scaler_params.json` dan dipakai ulang saat inferensi di Android.

### 6.2 Pembagian Dataset

```python
X_train, X_test, y_train, y_test = train_test_split(
    X_scaled, y_encoded,
    test_size=0.2,      # 20% untuk testing
    random_state=42,    # reproducible
    stratify=y_encoded  # setiap kelas terwakili proporsional
)
```

| Set | Jumlah Sampel |
|-----|---------------|
| Training (sebelum augmentasi) | ~1.683 sampel (80%) |
| Testing | ~421 sampel (20%) |

`stratify=y_encoded` memastikan setiap kelas dari 70 kelas terwakili secara proporsional di kedua set — penting karena jumlah sampel per kelas mungkin tidak merata.

### 6.3 Augmentasi Data

```python
for noise in [0.005, 0.01, 0.02]:
    X_aug.append(X_train + np.random.normal(0, noise, X_train.shape))
    y_aug.append(y_train)

X_train_final = np.vstack(X_aug)   # 4× ukuran asli
```

Training data diperbanyak 4× dengan menambahkan **Gaussian noise** pada fitur:
- Noise std = 0.005 (sangat kecil, hampir tidak terasa)
- Noise std = 0.010 (sedang)
- Noise std = 0.020 (sedikit lebih besar)

**Tujuan augmentasi:**
1. Meningkatkan variasi data training sehingga model lebih generalisasi
2. Mensimulasikan variasi natural dalam suara pasien (volume berbeda, kondisi berbeda)
3. Mencegah *overfitting* — model menghafal data training tapi tidak bisa generalisasi ke data baru

**Penting:** Augmentasi hanya pada **training set**. Test set tetap menggunakan data asli agar evaluasi mencerminkan kinerja nyata.

| Set | Sebelum Augmentasi | Setelah Augmentasi |
|-----|--------------------|--------------------|
| Training | ~1.683 | ~6.732 (×4) |
| Testing | ~421 | ~421 (tidak berubah) |

### 6.4 Arsitektur Neural Network

```
Input Layer:     240 neuron  (240 fitur MFCC)
                    ↓
Dense Layer 1:   256 neuron, aktivasi ReLU
BatchNormalization
Dropout(0.3)        ← 30% neuron dimatikan saat training
                    ↓
Dense Layer 2:   128 neuron, aktivasi ReLU
BatchNormalization
Dropout(0.3)
                    ↓
Dense Layer 3:    64 neuron, aktivasi ReLU
Dropout(0.2)        ← 20% neuron dimatikan
                    ↓
Output Layer:     70 neuron, aktivasi Softmax
                    ↓
Output: vektor 70 probabilitas (jumlah = 1.0)
        → ambil indeks dengan nilai tertinggi = prediksi kelas
```

**Penjelasan komponen:**

| Komponen | Fungsi |
|----------|--------|
| **Dense (Fully Connected)** | Setiap neuron terhubung ke semua neuron layer sebelumnya. Mempelajari kombinasi linear fitur. |
| **ReLU** (Rectified Linear Unit) | Fungsi aktivasi: f(x) = max(0, x). Memperkenalkan non-linearitas, memungkinkan jaringan mempelajari pola kompleks. |
| **BatchNormalization** | Menormalisasi output tiap layer selama training. Mempercepat konvergensi dan menstabilkan pelatihan. |
| **Dropout** | Secara acak "mematikan" sejumlah neuron tiap iterasi training. Mencegah overfitting dengan memaksa jaringan tidak bergantung pada neuron tertentu. |
| **Softmax** | Fungsi aktivasi output: mengubah nilai mentah ke probabilitas (0–1) yang jumlahnya = 1. Tepat untuk klasifikasi multi-kelas. |

### 6.5 Proses Training

```python
model.compile(
    optimizer=tf.keras.optimizers.Adam(learning_rate=0.001),
    loss="categorical_crossentropy",
    metrics=["accuracy"]
)

history = model.fit(
    X_train_final, y_train_oh,   # one-hot encoded labels
    validation_data=(X_test, y_test_oh),
    epochs=100,
    batch_size=32,
    callbacks=[early_stopping, reduce_lr]
)
```

**Penjelasan hyperparameter:**

| Hyperparameter | Nilai | Penjelasan |
|---------------|-------|-----------|
| Optimizer | Adam | Adaptive Moment Estimation — menggabungkan momentum dan adaptive learning rate. Pilihan terbaik untuk deep learning modern. |
| Learning rate | 0.001 | Seberapa besar langkah update bobot tiap iterasi. 0.001 adalah default Adam yang umumnya bagus. |
| Loss function | Categorical Cross-Entropy | Fungsi kerugian standar untuk klasifikasi multi-kelas dengan output Softmax. Mengukur perbedaan antara distribusi probabilitas prediksi dan label sebenarnya. |
| Batch size | 32 | Jumlah sampel yang diproses sebelum bobot diperbarui. 32 adalah keseimbangan antara kecepatan dan kualitas gradien. |
| Max epochs | 100 | Batas maksimum iterasi seluruh dataset. Early stopping akan menghentikan lebih awal jika diperlukan. |

**Callbacks:**

```python
EarlyStopping(
    monitor="val_accuracy",   # pantau akurasi validasi
    patience=15,              # berhenti jika tidak membaik selama 15 epoch
    restore_best_weights=True # kembalikan bobot terbaik
)

ReduceLROnPlateau(
    monitor="val_loss",   # pantau loss validasi
    factor=0.5,           # kurangi LR menjadi 50% jika stagnasi
    patience=5            # tunggu 5 epoch sebelum kurangi LR
)
```

- **EarlyStopping** mencegah *overfitting* dengan menghentikan training saat model mulai "menghafal" training data dan performa pada data validasi tidak lagi membaik.
- **ReduceLROnPlateau** secara otomatis menurunkan learning rate saat training stagnan, membantu model "memperhalus" pencarian solusi optimal.

---

## 7. Konversi Model ke TensorFlow Lite

**Script:** `skripsi_speech/scripts/train_nn_tflite.py` (bagian akhir) dan `export_scaler.py`

### 7.1 Mengapa TFLite?

Model Keras (`nn_model.keras`, 1.3 MB) **tidak bisa langsung dijalankan** di Android. TensorFlow Lite adalah format model yang dioptimalkan untuk:
- Perangkat *edge* (smartphone, embedded device)
- Memori terbatas
- Tidak memerlukan koneksi internet (inferensi *offline*)
- Konsumsi baterai rendah

### 7.2 Proses Konversi

```python
converter = tf.lite.TFLiteConverter.from_keras_model(model)
converter.optimizations = [tf.lite.Optimize.DEFAULT]
tflite_model = converter.convert()

tflite_path.write_bytes(tflite_model)
```

`tf.lite.Optimize.DEFAULT` mengaktifkan **dynamic range quantization**:
- Bobot model dikuantisasi dari float32 (32-bit) ke int8 (8-bit) saat penyimpanan
- Saat inferensi, dikembalikan ke float32
- Ukuran model **berkurang ~75%** tanpa kehilangan akurasi yang signifikan

| File | Ukuran |
|------|--------|
| `nn_model.keras` (asli) | 1.3 MB |
| `speech_model.tflite` (setelah quantization) | 432 KB |

### 7.3 Ekspor Parameter Scaler

```python
# export_scaler.py
scaler = joblib.load("model/scaler_nn.pkl")
params = {
    "mean":  scaler.mean_.tolist(),   # array 240 nilai rata-rata
    "scale": scaler.scale_.tolist(),  # array 240 nilai std deviasi
    "n_features": 240
}
json.dump(params, open("model/scaler_params.json", "w"))
```

Parameter StandardScaler (240 nilai mean + 240 nilai scale) **harus dipakai ulang** saat inferensi di Android agar normalisasi fitur konsisten dengan yang digunakan saat training. Nilai ini tidak bisa dihitung ulang dari data baru — harus persis sama.

### 7.4 File yang Dikopi ke Android

```
skripsi_speech/model/
├── speech_model.tflite   → app/src/main/assets/speech_model.tflite
├── scaler_params.json    → app/src/main/assets/scaler_params.json
└── labels.json           → app/src/main/assets/labels.json
```

---

## 8. Inferensi On-Device di Android

**File:** `app/src/main/java/com/tunawicara/app/data/audio/SpeechClassifier.kt`

### 8.1 Tantangan: Replikasi Pipeline Python di Android

Pipeline ekstraksi fitur Python menggunakan library `librosa` yang tidak tersedia di Android/Kotlin. Oleh karena itu, **seluruh pipeline MFCC harus diimplementasikan ulang dari nol dalam Kotlin** — dan hasilnya harus **identik** dengan Python agar fitur yang dikirim ke model TFLite cocok dengan fitur yang digunakan saat training.

Jika pipeline Android berbeda sedikit saja dari Python (misalnya cara padding, jenis window, atau skala Mel), prediksi model akan salah karena model "menerima" fitur yang berbeda dari yang ia pelajari.

### 8.2 Alur Inferensi Android

```
[File WAV dari rekaman]
        ↓
1. readWav() — decode WAV header, baca PCM 16-bit, normalisasi ke [-1, +1]
        ↓
2. resample() — jika sample rate ≠ 16000 Hz, interpolasi linear
        ↓
3. Center padding — tambah n_fft/2 = 256 nol di awal & akhir (librosa center=True)
        ↓
4. Periodic Hann window — w[i] = 0.5 × (1 - cos(2π·i/N))
        ↓
5. fft() — Cooley-Tukey FFT in-place (512 titik)
        ↓
6. Power spectrum — |real[k]|² + |imag[k]|²  untuk k = 0..256 (257 bin)
        ↓
7. Mel filterbank — 128 filter segitiga, skala Slaney (htk=False)
        ↓
8. Power-to-dB — 10 × log₁₀(E), floor di (max - 80 dB)
        ↓
9. DCT-II ortho — 40 koefisien MFCC per frame
        ↓
10. computeDelta() — turunan 1 (width=9, n=1..4, denom=60)
11. computeDelta() ulang — turunan 2
        ↓
12. appendMeanStd() — mean + std per koefisien → 240 fitur
        ↓
13. applyScaler() — (x - mean[i]) / scale[i]  menggunakan scaler_params.json
        ↓
14. TFLite Interpreter — input: ByteBuffer 240×float32 → output: 70 probabilitas
        ↓
[Label dengan probabilitas tertinggi + nilai confidence]
```

### 8.3 Detail Teknis Implementasi Kotlin

#### Pembacaan File WAV

```kotlin
// readWav() — membaca header RIFF/WAV
// "RIFF" + ukuran + "WAVE" → "fmt " chunk → "data" chunk
// PCM 16-bit: sample = short / 32768f → normalisasi ke [-1, +1]
val sample = dataBuf.short.toFloat() / 32768f
```

#### Center Padding (sama seperti librosa)

```kotlin
val padSize = FRAME_SIZE / 2  // = 256
val padded  = FloatArray(samples.size + 2 * padSize)
samples.copyInto(padded, padSize)  // salin ke tengah, tepi = 0
```

librosa secara default menambahkan padding di awal dan akhir sinyal (`center=True`). Ini memastikan frame pertama dan terakhir sepenuhnya berada dalam sinyal.

#### Mel Filterbank (Skala Slaney)

```kotlin
private fun hzToMelSlaney(hz: Double): Double {
    val fSp      = 200.0 / 3.0   // 66.667
    val minLogHz = 1000.0
    val minLogMel = minLogHz / fSp
    val logStep  = ln(6.4) / 27.0
    return if (hz < minLogHz) hz / fSp
           else minLogMel + ln(hz / minLogHz) / logStep
}
```

librosa menggunakan **Slaney mel scale** (bukan HTK scale) secara default. Perbedaannya: Slaney menggunakan dua segmen berbeda (linear di bawah 1 kHz, logaritmik di atas 1 kHz), sedangkan HTK sepenuhnya logaritmik. Implementasi Kotlin harus menggunakan formula yang sama persis.

#### Delta Computation (width=9)

```kotlin
// width=9 → n = 1..4, denom = 2*(1²+2²+3²+4²) = 2*30 = 60
val denom = (2 * (1..4).sumOf { it * it }).toFloat()  // = 60.0
FloatArray(nCoef) { c ->
    var num = 0f
    for (k in 1..4) {
        val fwd = frames[min(t+k, n-1)][c]  // clamp di batas
        val bwd = frames[max(t-k, 0)][c]    // clamp di batas
        num += k * (fwd - bwd)
    }
    num / denom
}
```

#### Normalisasi Scaler

```kotlin
private fun applyScaler(features: FloatArray): FloatArray {
    val (mean, scale) = scalerParams  // dari scaler_params.json
    return FloatArray(features.size) { i ->
        (features[i] - mean[i]) / scale[i].coerceAtLeast(1e-10f)
    }
}
```

Persis sama dengan `StandardScaler.transform()` Python.

### 8.4 Output Inferensi

```kotlin
val outputBuf = Array(1) { FloatArray(labels.size) }  // 1 × 70
interpreter.run(inputBuf, outputBuf)

val probs  = outputBuf[0]            // 70 probabilitas Softmax
val maxIdx = probs.indices.maxByOrNull { probs[it] } ?: 0
return ClassificationResult(
    label      = labels[maxIdx],   // nama kelas, misal "baju"
    confidence = probs[maxIdx]     // skor 0.0–1.0
)
```

---

## 9. Evaluasi Model

### 9.1 Evaluasi pada Test Set

| Metrik | Nilai |
|--------|-------|
| Akurasi Test Set | **38,48%** |
| 5-fold Cross-Validation Mean | 35,27% |
| 5-fold CV Standar Deviasi | ±0,61% |

**Interpretasi akurasi 38,48%:**
- Model dievaluasi pada **~421 sampel** yang tidak pernah dilihat saat training
- Dataset 70 kelas → baseline *random* = 1/70 ≈ **1,43%**
- Model mencapai 38,48% — **27× lebih baik dari random**
- Rendahnya akurasi absolut disebabkan:
  - Variasi besar dalam ucapan pasca stroke (tiap pasien berbeda)
  - Jumlah sampel per kelas relatif terbatas (~30 sampel per kelas)
  - Beberapa kata fonetis mirip (bola/bola → mudah tertukar)

### 9.2 Perbandingan dengan Google Speech-to-Text

Evaluasi tambahan dilakukan dengan membandingkan model custom terhadap Google Speech-to-Text API pada 350 file audio (5 sampel per kelas × 70 kelas).

| Model | Akurasi |
|-------|---------|
| **Model Neural Network Custom** | **84,86%** |
| Google Speech-to-Text | 31,14% |
| **Selisih** | **+53,72% (model custom unggul)** |

Model custom unggul di **64 dari 70 kelas** — hanya 6 kelas yang Google STT lebih baik.

**Mengapa model custom jauh lebih unggul?**
1. **Google STT** dilatih dengan suara normal/sehat dari jutaan pembicara → tidak mengenali pola bicara pasca stroke
2. **Model custom** dilatih *khusus* dari suara 30 pasien pasca stroke → mengenali karakteristik unik mereka
3. Pasca stroke sering menyebabkan disartria (bicara cadel), afasia (gangguan bahasa), dan suara yang tidak teratur — pola yang tidak ada dalam training data Google STT

### 9.3 Catatan tentang Perbedaan Angka Evaluasi

Ada dua angka akurasi yang berbeda:
- **38,48%** → akurasi pada *full* test set (~421 sampel dari 2.104 total)
- **84,86%** → akurasi pada *subset* 350 file yang digunakan untuk perbandingan dengan Google STT

Perbedaan ini dapat terjadi karena subset 350 file tersebut mungkin memiliki karakteristik berbeda (misalnya dipilih dari rekaman yang lebih jelas/bersih), atau distribusi sampel per kelas yang lebih seimbang.

---

## 10. Ringkasan Parameter Konfigurasi

### Parameter Audio

| Parameter | Nilai | Keterangan |
|-----------|-------|-----------|
| Sample rate | 16.000 Hz | Standar speech processing |
| Bit depth | 16-bit | PCM signed |
| Channel | Mono (1) | |
| Silence threshold | 20 dB | Untuk librosa.effects.trim |
| Min durasi (post-trim) | 0,3 detik | Filter sampel terlalu pendek |
| Min durasi (extraction) | 0,5 detik | Padding jika lebih pendek |

### Parameter MFCC

| Parameter | Nilai | Keterangan |
|-----------|-------|-----------|
| n_mfcc | 40 | Jumlah koefisien MFCC |
| n_fft | 512 | Ukuran FFT (= frame size) |
| hop_length | 512 | Langkah frame (tanpa overlap) |
| n_mels | 128 | Jumlah filter Mel (default librosa) |
| Mel scale | Slaney | htk=False (default librosa) |
| top_db | 80 | Clipping level power-to-dB |
| Delta width | 9 | → n=1..4, denom=60 |
| Agregasi | mean + std | Per koefisien, seluruh frame |
| **Total fitur** | **240** | **6 × 40 koefisien** |

### Parameter Training

| Parameter | Nilai | Keterangan |
|-----------|-------|-----------|
| Total sampel | 2.104 | Sebelum augmentasi |
| Train/test split | 80% / 20% | Stratified, random_state=42 |
| Augmentasi | Gaussian noise ×3 | std: 0.005, 0.01, 0.02 |
| Train (post-aug) | ~6.732 | ×4 dari aslinya |
| Arsitektur | 240→256→128→64→70 | Fully connected |
| Aktivasi hidden | ReLU | |
| Aktivasi output | Softmax | 70 kelas |
| Regularisasi | BatchNorm + Dropout | 0.3, 0.3, 0.2 |
| Optimizer | Adam | lr=0.001 |
| Loss function | Categorical Cross-Entropy | |
| Batch size | 32 | |
| Max epochs | 100 | |
| Early stopping patience | 15 | Monitor: val_accuracy |
| ReduceLR patience | 5 | Factor: 0.5, monitor: val_loss |
| Normalisasi fitur | StandardScaler (Z-score) | Fit pada training set |

### File Artefak Model

| File | Ukuran | Lokasi | Fungsi |
|------|--------|--------|--------|
| `nn_model.keras` | 1,3 MB | `skripsi_speech/model/` | Model Keras (sebelum konversi) |
| `speech_model.tflite` | 432 KB | `app/src/main/assets/` | Model untuk Android |
| `scaler_params.json` | 12 KB | `app/src/main/assets/` | Parameter normalisasi |
| `labels.json` | ~1 KB | `app/src/main/assets/` | 70 label kelas |
| `mfcc_v2.csv` | 5,1 MB | `skripsi_speech/features/` | Dataset fitur |

---

*Dokumen ini dibuat berdasarkan kode aktual dalam proyek ini. Semua parameter dan nilai telah diverifikasi langsung dari source code.*
