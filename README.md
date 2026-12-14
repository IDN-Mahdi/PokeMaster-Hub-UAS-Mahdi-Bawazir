# PokéMaster Hub

PokéMaster Hub adalah aplikasi ensiklopedia dan alat bantu analisis tim Pokémon (National Dex 1.025 & Johto HGSS 256) yang dikembangkan sebagai proyek pengembangan berkelanjutan dari Ujian Tengah Semester (UTS) ke Ujian Akhir Semester (UAS) untuk mata kuliah Pemrograman Mobile (Teori & Praktikum) dan Pemrograman Multiplatform.

## Identitas Pengembang

- **Nama:** Mahdi Bawazir
- **NIM:** 240605110021
- **Program Studi:** Teknik Informatika
- **Institusi:** UIN Maulana Malik Ibrahim Malang
- **Application ID:** `com.mahdi.pokemasterhub`

## Deskripsi Singkat

Aplikasi ini menyediakan katalog 1.025 spesies Pokémon lengkap dengan filter regional dan era generasi, penyusun tim (Party Lab) 6 slot dengan kalkulator kelemahan dan cakupan serangan, panduan efektivitas tipe beserta latihan (drills), profil Trainer Hall of Fame, perbandingan head-to-head 1v1 secara langsung melalui PokéAPI v2, serta dukungan fitur perangkat (kamera, galeri, dan notifikasi lokal).

## Fitur Utama (Versi UTS)

1. **National Pokédex (1.025 Spesies)**
   - Mendukung dua mode kerja: **Picker** (rating Like/Dislike dengan tag Icon, Design, Party) dan **Tracker** (status Unseen, Seen, Caught).
   - Pengaturan kepadatan grid 1 hingga 5 kolom, pencarian berdasarkan nama atau nomor Dex, toggle sprite Shiny global, serta tampilan grup keluarga evolusi.
   - Sinkronisasi era tipe (`Gen 1`, `Gen 2–5`, `Gen 6–9`) termasuk penyesuaian otomatis 22 spesies Pre-Fairy (seperti Clefable, Gardevoir, Togekiss) dan Magnemite/Magneton pada era sebelum tipe Steel/Fairy.
2. **Party Lab (6-Slot Team Builder)**
   - Penyusunan 6 slot Pokémon dengan tampilan 2×3 dock atau daftar lengkap, pengaturan 4 tipe serangan + 1 Secret Type, dan pembagian kategori Physical/Special.
   - Analisis defensif tim (kelemahan bertumpuk 2×/4×, resistensi, imunitas) dan matriks cakupan serangan (coverage dan blind spots).
3. **Matchup Calculator & Type Mentor**
   - Kalkulator efektivitas tipe untuk kombinasi mono-type maupun dual-type, analogi logika tipe, serta latihan kuis interaktif (Battle Drills) dengan penyimpanan rekor streak.
4. **Johto HGSS Curator & Trainer Cup**
   - Pengelolaan 129 keluarga evolusi Johto, Type Specialists Board dengan kuota per tipe, pelacak 256 Johto Pokédex, dan Top 50 Ranker.
   - Kartu Hall of Fame Trainer untuk menampilkan komposisi tim aktif.
5. **Penyimpanan Data Lokal 3 Lapis**
   - **SharedPreferences:** preferensi mode mekanik, streak kuis, kuota tipe, dan path avatar Trainer.
   - **SQLite:** penyimpanan rating Pokémon, status tracker, slot party, dan riwayat perbandingan.
   - **File JSON Lokal:** penyimpanan cadangan (`export`/`import` JSON) serta cache respons API luring.

## Penambahan & Pengembangan (Versi UAS)

### 1. Halaman Baru: Versus Compare Lab (`VersusCompareScreen`)
- Perbandingan 1v1 antar dua spesies Pokémon secara langsung: perbandingan 6 Base Stats (HP, Attack, Defense, Sp. Atk, Sp. Def, Speed) beserta selisih BST, penentuan keunggulan Speed Tier, dan kalkulasi multiplier STAB ofensif maupun defensif.
- Pengambilan data live dari REST API **PokéAPI v2** (`GET /api/v2/pokemon/{id}`) untuk menampilkan ability, tinggi/berat, cry audio, dan artwork resmi dengan penanganan asinkron 3 kondisi (`Loading`, `Success`, dan `Error` dengan tombol Retry serta fallback cache lokal).
- Penyimpanan catatan perbandingan (CRUD) ke tabel SQLite `saved_comparisons` beserta dukungan ekspor/impor pada format cadangan JSON v4.

### 2. Sistem Navigasi Multi-Akses
- **Navigation Drawer:** akses langsung ke Pokédex, Party Lab, Matchup, Trainer & Cup, serta halaman baru Versus Compare Lab.
- **Quick-Access Action:** tombol pintas di header Pokédex untuk langsung membuka Versus Compare Lab.
- **Navigasi Kontekstual dengan Argumen:** tombol **Compare 1v1** di modal detail Pokémon yang otomatis memuat Pokémon terpilih sebagai Fighter A pada rute `'/versus-compare'`, lengkap dengan navigasi kembali (`Back` / `Navigator.pop`).

### 3. Device Capabilities & Runtime Permission Handling
- **Kamera & Galeri (Trainer Portrait & Matchup Proof):** pengguna dapat mengambil foto langsung menggunakan kamera perangkat atau memilih gambar dari galeri untuk foto profil Trainer (disimpan ke SharedPreferences) dan bukti tangkapan layar matchup di Versus Compare Lab (disimpan ke kolom `photo_path` SQLite).
- **Penyalinan File Internal Asinkron:** gambar yang dipilih/diambil disalin secara asinkron ke direktori penyimpanan internal aplikasi sehingga tetap tersedia saat aplikasi dibuka kembali.
- **Notifikasi Lokal:** pengiriman notifikasi taktis pada channel `pokemaster_tactical_channel` saat catatan matchup baru disimpan atau saat pengguna menguji pengingat di halaman Trainer.
- **Penanganan Izin 3 Kondisi:** menangani status izin `Granted`, `Denied` (menampilkan penjelasan alasan izin), dan `Permanently Denied` (menyediakan pintasan langsung ke Pengaturan Aplikasi perangkat).

## Teknologi & Package

### Modul Flutter (`lib/` & `pubspec.yaml`)
- **Flutter & Dart** (`sdk >= 3.2.0`)
- `http: ^1.2.0` — permintaan HTTP ke PokéAPI v2
- `shared_preferences: ^2.2.2` — penyimpanan key-value lokal
- `sqflite: ^2.3.2` & `path: ^1.9.0` — basis data SQLite lokal (`ratings`, `tracker`, `party_slots`, `saved_comparisons`)
- `path_provider: ^2.1.2` — akses direktori file untuk cadangan JSON dan salinan foto internal
- `audioplayers: ^6.0.0` — pemutaran audio Pokémon cry
- `image_picker: ^1.1.2` — akses kamera dan galeri perangkat
- `permission_handler: ^11.3.1` — manajemen runtime permission (`camera`, `photos`, `notification`)
- `flutter_local_notifications: ^17.2.2` — penjadwalan dan tampilan notifikasi lokal

### Modul Android Native (`app/`)
- **Kotlin** & **Jetpack Compose** (Material 3)
- **Coroutines & StateFlow** untuk state management dan operasi asinkron
- **SQLiteOpenHelper** (`AppDatabaseHelper`, versi skema 4), `SharedPreferences`, dan `org.json` untuk persistensi data
- **Coil** untuk pemuatan sprite dan foto lokal
- **FileProvider**, `ActivityResultContracts.TakePicture`, `PickVisualMedia`, serta `NotificationCompat` untuk kapabilitas perangkat
- **JUnit 4 & Robolectric** untuk pengujian unit lokal

## Struktur Proyek

```text
.
├── app/                         # Modul aplikasi Android (Kotlin & Jetpack Compose)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/example/
│       │       ├── MainActivity.kt
│       │       ├── ai/          # Engine rekomendasi tim lokal
│       │       ├── data/        # Model, SQLite, SharedPreferences, JSON, PokéAPI client
│       │       ├── device/      # Media & notifikasi lokal Android
│       │       └── ui/          # ViewModel, tema, komponen, dan layar utama + VersusCompareScreen
│       └── test/                # Unit test & Robolectric test
├── lib/                         # Modul aplikasi Flutter (Dart)
│   ├── main.dart                # Root app, Drawer, dan konfigurasi Named Route '/versus-compare'
│   ├── models/pokemon_model.dart
│   ├── screens/versus_compare_screen.dart
│   └── services/                # pokeapi_service.dart, persistence_service.dart, device_capability_service.dart
├── pubspec.yaml                 # Konfigurasi dependency Flutter
├── build.gradle.kts             # Konfigurasi Gradle root
└── README.md
```

## Cara Menjalankan Aplikasi

### 1. Menjalankan Versi Flutter
Pastikan Flutter SDK (minimal Dart 3.2) telah terpasang:

```bash
flutter pub get
flutter run
```

### 2. Menjalankan Versi Android (Gradle / Android Studio)
Pastikan JDK 17 dan Android SDK telah terkonfigurasi:

```bash
./gradlew :app:assembleDebug
```

Untuk menjalankan unit test lokal:

```bash
./gradlew :app:testDebugUnitTest
```

## Sumber Data

Data spesies, statistik dasar, ability, dan sprite Pokémon bersumber dari [PokéAPI v2](https://pokeapi.co/).
