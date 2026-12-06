# Obatku — Aplikasi Pengingat Jadwal Minum Obat & Manajemen Stok Obat

**Obatku** adalah aplikasi Android berbasis **Kotlin** dengan arsitektur **MVVM** yang membantu pengguna mencatat daftar obat pribadi, memantau ketersediaan stok, menjadwalkan pengingat minum obat tepat waktu dengan notifikasi bersuara, mencatat riwayat konsumsi harian, serta mengunduh laporan rekap dalam format PDF.

> **Repositori GitHub:** https://github.com/nazzsaall/apk-pengingat-obat

---

## Identitas Mahasiswa

| Keterangan | Data |
| --- | --- |
| **Nama** | *(Isi Nama Lengkap Anda)* |
| **NIM** | *(Isi NIM Anda)* |
| **Mata Kuliah** | Mobile Programming (UAS) |
| **Judul Aplikasi** | Obatku — Pengingat Jadwal Minum Obat & Manajemen Stok Obat |
| **Link GitHub** | https://github.com/nazzsaall/apk-pengingat-obat |
| **Link Download APK** | *(Isi link GitHub Releases / Firebase App Distribution setelah build Signed APK)* |

---

## Daftar Fitur Utama

### 1. Autentikasi Pengguna (Firebase Authentication)
- **Registrasi & Login** ([LoginFragment](app/src/main/java/com/example/uasnazwapm/ui/auth/LoginFragment.kt), [RegisterFragment](app/src/main/java/com/example/uasnazwapm/ui/auth/RegisterFragment.kt)) dengan validasi input ([AuthValidator](app/src/main/java/com/example/uasnazwapm/util/AuthValidator.kt)).
- **Sesi Tersimpan Otomatis**: pengguna yang sudah masuk langsung diarahkan ke layar **Beranda**.
- **Logout dengan Konfirmasi**: melalui dialog konfirmasi pada tab **Profil** ([ProfileFragment](app/src/main/java/com/example/uasnazwapm/ui/profile/ProfileFragment.kt)).
- **Penanganan Error Jaringan & Auth**: menampilkan banner pesan error yang jelas saat kredensial salah, email sudah terdaftar, atau tidak ada koneksi internet ([NetworkUtils](app/src/main/java/com/example/uasnazwapm/util/NetworkUtils.kt)).

### 2. Pengelolaan Data Obat / CRUD (Cloud Firestore)
- **Create & Update**: formulir tambah/ubah data obat ([MedicineFormFragment](app/src/main/java/com/example/uasnazwapm/ui/medicine/MedicineFormFragment.kt)) dengan validasi lengkap ([MedicineValidator](app/src/main/java/com/example/uasnazwapm/util/MedicineValidator.kt)).
- **Read**: daftar obat ditampilkan dalam `RecyclerView` ([MedicineAdapter](app/src/main/java/com/example/uasnazwapm/ui/medicine/MedicineAdapter.kt)) lengkap dengan lencana status stok (*Aman*, *Menipis <= 5*, *Habis = 0*).
- **Delete**: penghapusan data obat dilengkapi dialog konfirmasi di halaman detail.
- **Atribut Entitas Obat (`Medicine`)**: `name`, `category`, `form`, `dosage`, `stock`, `frequency`, `notes`, `reminderHour`, `reminderMinute`, `reminderEnabled`, `createdAt`.

### 3. Pencarian & Filter Kategori
- Pencarian *real-time* berdasarkan nama obat, dosis, atau catatan pada layar **Daftar Obat** ([MedicineListFragment](app/src/main/java/com/example/uasnazwapm/ui/medicine/MedicineListFragment.kt)).
- Filter kategori horizontal menggunakan `ChipGroup`: *Semua*, *Umum*, *Antibiotik*, *Vitamin & Suplemen*, *Penyakit Kronis*, *Pereda Nyeri & Demam*, dan *Alergi*.
- Menampilkan *empty search state* khusus bila hasil pencarian/filter tidak ditemukan.

### 4. Halaman Detail, Beranda, Riwayat & Navigasi
- **Beranda** ([HomeFragment](app/src/main/java/com/example/uasnazwapm/ui/home/HomeFragment.kt)): sapaan pengguna aktif, ringkasan peringatan stok menipis, daftar jadwal obat hari ini, serta tombol cepat **Minum** & **Tambah Obat**.
- **Detail Obat** ([MedicineDetailFragment](app/src/main/java/com/example/uasnazwapm/ui/medicine/MedicineDetailFragment.kt)): terbuka saat item obat diketuk; menyediakan aksi **Tandai Sudah Diminum** (otomatis mengurangi stok dan mencatat ke riwayat), **Lewati Jadwal**, **Uji Notifikasi Pengingat**, **Edit Obat**, dan **Hapus Obat**.
- **Riwayat Konsumsi** ([HistoryFragment](app/src/main/java/com/example/uasnazwapm/ui/history/HistoryFragment.kt)): menampilkan log konsumsi obat harian melalui [HistoryAdapter](app/src/main/java/com/example/uasnazwapm/ui/history/HistoryAdapter.kt).
- **Navigasi**: Single-Activity ([MainActivity](app/src/main/java/com/example/uasnazwapm/MainActivity.kt)) dengan Jetpack Navigation ([nav_graph.xml](app/src/main/res/navigation/nav_graph.xml)) dan `BottomNavigationView` 4 tab (*Beranda, Obat, Riwayat, Profil*).

### 5. Integrasi Fitur Perangkat: Notifikasi Alarm & Unduh Laporan PDF
- **Notifikasi Lokal Terjadwal Tepat Waktu** ([MedicineNotificationHelper](app/src/main/java/com/example/uasnazwapm/notification/MedicineNotificationHelper.kt), [MedicineReminderReceiver](app/src/main/java/com/example/uasnazwapm/notification/MedicineReminderReceiver.kt), [BootCompletedReceiver](app/src/main/java/com/example/uasnazwapm/notification/BootCompletedReceiver.kt)):
  - Menggunakan `AlarmManager` (`setAlarmClock` dengan *fallback* `setAndAllowWhileIdle`) agar notifikasi muncul tepat di jam & menit yang dipilih.
  - Dilengkapi nada dering kustom harmonik nyaring ([obatku_reminder_chime.wav](app/src/main/res/raw/obatku_reminder_chime.wav)) pada kanal audio `USAGE_ALARM`, pola getar, serta tombol aksi **Tunda 10 Menit** dan **Tutup**.
  - Meminta izin runtime `POST_NOTIFICATIONS` (Android 13+) serta panduan izin `SCHEDULE_EXACT_ALARM` (Android 12+) secara aman—aplikasi tetap berjalan normal bila izin ditolak.
  - Otomatis mengirim peringatan stok menipis saat sisa stok `<= 5`.
- **Unduh Laporan PDF** ([ObatkuPdfReportExporter](app/src/main/java/com/example/uasnazwapm/util/ObatkuPdfReportExporter.kt)):
  - Tersedia di tab **Riwayat** dan **Profil** untuk mengekspor rekap daftar stok obat + riwayat konsumsi ke file PDF (`Obatku_Laporan_<timestamp>.pdf`) di folder **`Downloads`** menggunakan `PdfDocument` & `MediaStore.Downloads` (atau `FileProvider` pada Android 8–9), lengkap dengan tombol **Buka** langsung dari Snackbar.

### 6. Desain UI/UX Modern
- Palet **pastel ungu-pink** konsisten untuk *Light* & *Dark Mode* ([colors.xml](app/src/main/res/values/colors.xml), [themes.xml](app/src/main/res/values/themes.xml)).
- Tipografi modern **Plus Jakarta Sans** ([font_plus_jakarta_sans.xml](app/src/main/res/font/font_plus_jakarta_sans.xml)).
- Ikon aplikasi dan lencana berkarakter unik ([ic_obatku_cat.png](app/src/main/res/drawable-nodpi/ic_obatku_cat.png)).
- State UI seragam (*Loading*, *Empty*, dan *Error* dengan tombol *Coba Lagi*) pada [layout_state_view.xml](app/src/main/res/layout/layout_state_view.xml) dan seluruh teks dikelola di [strings.xml](app/src/main/res/values/strings.xml).

---

## Teknologi yang Digunakan

| Komponen | Teknologi |
| --- | --- |
| **Bahasa** | Kotlin `2.1.10` |
| **UI & Layout** | XML, Material Design 3 (`1.12.0`), ConstraintLayout (`2.2.0`), ViewBinding |
| **Arsitektur** | MVVM (`AndroidViewModel` / `ViewModel`, `StateFlow`, `Repository`) |
| **Navigasi** | Jetpack Navigation Component (`2.8.5`) & `BottomNavigationView` |
| **Backend & Cloud** | Firebase Authentication & Cloud Firestore (Firebase BoM `33.7.0`) |
| **Penjadwalan & Notifikasi** | `AlarmManager`, `BroadcastReceiver`, `NotificationCompat`, `WorkManager` (`2.10.0`) |
| **Ekspor PDF** | Android `PdfDocument` + `MediaStore.Downloads` + `FileProvider` |
| **Minimum / Target SDK** | `minSdk = 26` (Android 8.0), `targetSdk = 37`, `compileSdk = 37` |

---

## Struktur Koleksi Cloud Firestore

### 1. Koleksi `medicines`
Menyimpan data obat per pengguna (`userId`):

```json
{
  "id": "auto_doc_id",
  "userId": "firebase_auth_uid",
  "name": "Paracetamol 500mg",
  "category": "PAIN_RELIEF",
  "form": "TABLET",
  "dosage": "1 tablet",
  "stock": 10,
  "frequency": "3x sehari sesudah makan",
  "notes": "Minum bila demam",
  "reminderHour": 8,
  "reminderMinute": 0,
  "reminderEnabled": true,
  "createdAt": 1765000000000
}
```

### 2. Koleksi `intake_history`
Menyimpan catatan riwayat konsumsi obat per pengguna (`userId`):

```json
{
  "id": "auto_doc_id",
  "userId": "firebase_auth_uid",
  "medicineId": "medicine_doc_id",
  "medicineName": "Paracetamol 500mg",
  "dosage": "1 tablet",
  "status": "TAKEN",
  "timestamp": 1765003600000
}
```

---

## Struktur Direktori Proyek

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/uasnazwapm/
│   ├── MainActivity.kt
│   ├── data/
│   │   ├── model/          # Medicine, MedicineEnums, IntakeHistory, UserSession
│   │   └── repository/     # AuthRepository, MedicineRepository
│   ├── notification/       # MedicineNotificationHelper, MedicineReminderReceiver, BootCompletedReceiver
│   ├── ui/
│   │   ├── auth/           # LoginFragment, RegisterFragment
│   │   ├── history/        # HistoryFragment, HistoryAdapter
│   │   ├── home/           # HomeFragment
│   │   ├── medicine/       # MedicineListFragment, MedicineFormFragment, MedicineDetailFragment, MedicineAdapter
│   │   └── profile/        # ProfileFragment
│   ├── util/               # AuthValidator, MedicineValidator, NetworkUtils, UiState, ObatkuPdfReportExporter, PdfUiExtensions
│   └── viewmodel/          # AuthViewModel, MainViewModel, MedicineViewModel
└── res/
    ├── drawable/ & drawable-nodpi/
    ├── font/               # Plus Jakarta Sans (Regular, Medium, SemiBold, Bold)
    ├── layout/             # XML layout seluruh layar & item RecyclerView
    ├── menu/               # bottom_nav_menu.xml
    ├── navigation/         # nav_graph.xml
    ├── raw/                # obatku_reminder_chime.wav
    └── values/ & values-night/
```

---

## Cara Menjalankan & Build Proyek

1. Buka folder proyek di **Android Studio** dan tunggu proses Gradle Sync selesai.
2. Pastikan file `app/google-services.json` terkonfigurasi untuk proyek Firebase Anda (Authentication Email/Password & Cloud Firestore aktif).
3. Jalankan aplikasi ke emulator/perangkat fisik dengan menekan **Run (`▶`)** atau melalui terminal:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
4. Untuk menjalankan unit test ([AuthValidatorTest](app/src/test/java/com/example/uasnazwapm/AuthValidatorTest.kt), [MedicineValidatorTest](app/src/test/java/com/example/uasnazwapm/MedicineValidatorTest.kt), [NotificationTimingTest](app/src/test/java/com/example/uasnazwapm/NotificationTimingTest.kt)):
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```
5. Untuk membuat **Signed APK** rilis UAS:
   - Di Android Studio: **Build -> Generate Signed Bundle / APK... -> APK** -> pilih keystore -> pilih build variant **release**.
   - Unggah file `.apk` ke **GitHub Releases** pada repositori ini.

---

## Checklist Penilaian UAS

| No | Fitur Wajib | Status |
| --- | --- | --- |
| 1 | Autentikasi (login, registrasi, logout, sesi tersimpan, pesan error) | Terpenuhi |
| 2 | CRUD data utama dengan penyimpanan persisten (Cloud Firestore + RecyclerView) | Terpenuhi |
| 3 | Pencarian dan filter kategori | Terpenuhi |
| 4 | Halaman detail dan navigasi (`BottomNavigationView`, back stack, rotasi aman) | Terpenuhi |
| 5 | Integrasi layanan perangkat (Notifikasi lokal terjadwal `AlarmManager` + izin runtime, serta unduh laporan PDF) | Terpenuhi |
| 6 | UI/UX Material Design + loading/empty/error state + `strings.xml` | Terpenuhi |
| 7 | Validasi input dan stabilitas | Terpenuhi |
| 8 | Signed APK + link distribusi | Siap dibuat untuk rilis |
