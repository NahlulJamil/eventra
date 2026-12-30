# Eventra

**Eventra** adalah aplikasi manajemen dan publikasi event kampus berbasis Android yang dirancang untuk mahasiswa.
Aplikasi ini menghubungkan tiga peran utama dalam satu alur kerja:

- **Mahasiswa** — menjelajahi event kampus, menyimpan event favorit, dan mengajukan event baru.
- **Panitia** — mahasiswa yang pengajuan event-nya disetujui, lalu mengelola informasi dan jadwal event miliknya.
- **Admin** — memverifikasi pengajuan event, mengelola data event dan pengguna, serta mengembalikan role panitia menjadi mahasiswa setelah event selesai.

Proyek ini terdiri dari dua aplikasi Android (`mahasiswa` dan `admin`), satu library bersama (`shared`), dan satu backend Node.js (`backend`) untuk penanganan upload berkas.

---

## Daftar Isi

- [Fitur Utama](#fitur-utama)
- [Alur Kerja Sistem](#alur-kerja-sistem)
- [Arsitektur](#arsitektur)
- [Teknologi yang Digunakan](#teknologi-yang-digunakan)
- [Struktur Proyek](#struktur-proyek)
- [Model Data Firestore](#model-data-firestore)
- [Backend API](#backend-api)
- [Cara Menjalankan](#cara-menjalankan)
- [Rencana Pengembangan](#rencana-pengembangan)
- [Tim Pengembang](#tim-pengembang)

---

## Fitur Utama

### 1. Aplikasi Mahasiswa & Panitia (`mahasiswa`)

Satu aplikasi Android dengan tampilan yang menyesuaikan role pengguna di Firestore.

**Untuk Mahasiswa**

- Login dan registrasi menggunakan akun Google melalui Firebase Authentication.
- Melengkapi profil (nama lengkap, NIM, nomor WhatsApp) saat pertama kali masuk.
- Beranda event kampus dengan pencarian dan filter kategori (Seminar, Workshop, Kompetisi, Olahraga, Seni, dan lainnya).
- Detail event: jadwal, lokasi beserta peta, penyelenggara, deskripsi, persyaratan peserta, linimasa pendaftaran, dan narahubung.
- Pendaftaran event melalui tautan formulir eksternal panitia (membuka Custom Tab).
- Menyimpan dan menghapus event favorit (`favoriteEventIds`).
- Halaman **Status Proposal** untuk memantau pengajuan event (PENDING, APPROVED, REJECTED beserta alasan penolakan).
- Halaman **Notifikasi** untuk pembaruan status pengajuan dan pengingat event.
- **Pengajuan Event**: formulir lengkap dengan unggah poster (JPG/PNG) dan proposal (PDF) ke Supabase Storage.
- Profil pengguna dan logout.

**Untuk Panitia**

- Dashboard panitia yang menampilkan event aktif yang sedang dikelola (`activeEventId`).
- Mengelola informasi event (nama, kategori, penyelenggara, lokasi, deskripsi, dan jadwal).
- Mengubah jadwal kegiatan: tanggal event, jam mulai/selesai, serta periode buka/tutup pendaftaran.
- Melihat timeline acara dan jumlah favorit event.
- Pratinjau tampilan publik event dan detail event.
- Menjelajahi event kampus lain.
- Notifikasi dan profil panitia.

### 2. Aplikasi Admin (`admin`)

Aplikasi Android terpisah yang hanya dapat diakses oleh akun dengan role `admin`.

- Login Google dan pemeriksaan akses role admin secara real-time.
- **Dashboard** berisi ringkasan status pengajuan, jumlah event disetujui, jumlah mahasiswa dan panitia aktif, pengajuan tertunda, serta pengajuan terbaru.
- **Pengajuan**: daftar pengajuan dengan pencarian, filter status (Pending/Approved/Rejected), dan filter kategori.
- **Detail Verifikasi Pengajuan**: melihat poster, membuka proposal PDF, melihat lokasi di Google Maps, serta memutuskan **Setujui** atau **Tolak** (dengan alasan penolakan).
- Persetujuan pengajuan dijalankan dalam satu transaksi Firestore:
  - status pengajuan berubah menjadi `APPROVED`,
  - dokumen event baru dibuat di koleksi `events`,
  - role pengaju berubah menjadi `panitia` dengan `activeEventId` terisi,
  - notifikasi dikirim ke pengguna.
- **Event Kampus**: daftar dan detail event yang sudah disetujui.
- **Pergantian Role Panitia**: admin dapat mengembalikan role panitia menjadi `mahasiswa` setelah event selesai.
- Menerima notifikasi FCM saat ada pengajuan event baru.
- Profil admin dan logout.

### 3. Backend (`backend`)

- REST API berbasis Express untuk pengecekan kesehatan layanan dan upload berkas pengajuan.
- Validasi token Firebase ID dan role `mahasiswa` sebelum upload.
- Validasi format berkas: poster JPG/PNG, proposal PDF, ukuran maksimal 10 MB per file.
- Penyimpanan berkas ke Supabase Storage dengan struktur path `{uid}/poster/{uuid}.{ext}` dan `{uid}/proposal/{uuid}.pdf`.
- Kompatibel dengan Firebase Admin SDK untuk verifikasi autentikasi dan pengecekan role melalui Firestore.

---

## Alur Kerja Sistem

```
Mahasiswa
   │  login Google (Firebase Auth)
   │  lengkapi profil (nama, NIM, WhatsApp)
   ▼
Isi formulir pengajuan event
   │  upload poster (JPG/PNG) + proposal (PDF)
   │  menyimpan dokumen ke Firestore koleksi "pengajuan_events" (status PENDING)
   ▼
Notifikasi FCM ke topik admin_notifications
   ▼
Admin meninjau detail pengajuan
   ├── Setujui ──► status APPROVED
   │               buat dokumen "events" (status ACTIVE)
   │               user.role = panitia, user.activeEventId = eventId
   │               notifikasi "disetujui" ke mahasiswa
   │               mahasiswa kini mengakses Dashboard Panitia
   │
   └── Tolak ────► status REJECTED + rejectionReason
                   notifikasi "ditolak" ke mahasiswa

Setelah event selesai
   └── Admin memproses Pergantian Role: panitia → mahasiswa
```

Catatan: pendaftaran peserta event saat ini dilakukan melalui tautan formulir eksternal yang disediakan panitia, bukan pendaftaran internal di aplikasi.

---

## Arsitektur

```
┌─────────────────────────┐        ┌─────────────────────────┐
│  App Mahasiswa/Panitia  │        │      App Admin          │
│  (Kotlin + Compose)     │        │  (Kotlin + Compose)     │
└───────────┬─────────────┘        └───────────┬─────────────┘
            │                                  │
            │ Firebase Auth / Firestore / FCM  │
            │ Supabase Storage (upload file)   │ Supabase Storage (baca file)
            ▼                                  ▼
┌────────────────────────────────────────────────────────────┐
│        Firebase Authentication + Cloud Firestore            │
│        Firebase Cloud Messaging (FCM)                       │
└────────────────────────────┬───────────────────────────────┘
                             │
                 ┌───────────┴────────────┐
                 │  Backend Express (ops.)│
                 │  Firebase Admin SDK    │
                 │  Multer + Supabase     │
                 └───────────┬────────────┘
                             ▼
                    Supabase Storage
                    bucket: eventra-poster
```

- Aplikasi Android membaca/menulis data langsung ke **Cloud Firestore** secara real-time menggunakan snapshot listener.
- Autentikasi menggunakan **Firebase Authentication** (Google Sign-In via Firebase UI Auth).
- Upload poster dan proposal pada aplikasi mahasiswa dilakukan langsung ke **Supabase Storage** melalui `UploadPengajuanApi`; backend Express menyediakan jalur upload alternatif yang memvalidasi token Firebase dan role mahasiswa di sisi server.
- **Firebase Cloud Messaging** digunakan untuk notifikasi pengajuan baru ke admin dan pembaruan status ke mahasiswa.
- Modul `shared` berisi komponen UI dan utilitas yang dipakai kedua aplikasi (login, profil, top bar, avatar, dan `SharedUtil`).

---

## Teknologi yang Digunakan

### Android

| Komponen | Teknologi |
|---|---|
| Bahasa | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Navigasi | Compose Navigation |
| Arsitektur | ViewModel + StateFlow + Repository |
| Autentikasi | Firebase Authentication (Google), Firebase UI Auth |
| Database | Cloud Firestore |
| Notifikasi | Firebase Cloud Messaging |
| Gambar | Coil |
| HTTP Client | OkHttp |
| Storage | Supabase Storage |
| Build | Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`) |

Versi utama: AGP `9.4.1`, Kotlin `2.4.0`, Compose BOM `2026.02.01`, `compileSdk`/`targetSdk` 37, `minSdk` 26.

### Backend

| Komponen | Teknologi |
|---|---|
| Runtime | Node.js |
| Framework | Express 5 |
| Autentikasi | Firebase Admin SDK |
| Upload | Multer (memory storage, limit 10 MB/file) |
| Storage | Supabase (`@supabase/supabase-js`) |
| Konfigurasi | dotenv |

---

## Struktur Proyek

```
eventra/
├── admin/                     # Aplikasi Android untuk admin
│   ├── google-services.json
│   └── src/main/java/com/nahluljamil0075/admin/
│       ├── data/              # Repository, model profil & pengajuan
│       ├── service/           # AdminFcmService
│       ├── ui/component/      # Komponen UI admin
│       ├── ui/screen/         # auth, main (dashboard), pengajuan, event, pergantian, profile
│       ├── ui/theme/
│       └── util/              # AdminNotificationHelper
│
├── mahasiswa/                 # Aplikasi Android untuk mahasiswa & panitia
│   └── src/main/java/com/wanda0002/mobpro2m/
│       ├── data/              # Repository, model, UploadPengajuanApi, EventraApiConfig
│       ├── service/           # FcmService
│       ├── ui/screen/         # auth, main (dashboard panitia), user (home, detail, favorit, dll.)
│       ├── ui/viewmodel/      # HomeViewModel, NotifikasiViewModel
│       ├── ui/theme/
│       └── util/              # PengajuanNotificationHelper
│
├── shared/                    # Library Android bersama
│   └── src/main/java/com/wanda0002/mobpro2s/
│       ├── auth/ui/           # LoginScreen, ProfileScreen, UserProfileCard, dll.
│       ├── ui/                # WelcomeScreen, komponen bersama
│       └── util/              # SharedUtil
│
├── backend/                   # Backend Node.js/Express
│   ├── index.js               # Entry point, /health, /api/upload
│   ├── uploadRoutes.js        # Route upload pengajuan
│   ├── firebaseAuth.js        # Middleware verifikasi token & role
│   ├── supabaseClient.js      # Inisialisasi Supabase
│   ├── supabaseStorage.js     # Upload/hapus file
│   └── package.json
│
├── gradle/libs.versions.toml  # Version catalog dependensi
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## Model Data Firestore

Ringkasan koleksi utama yang digunakan aplikasi:

| Koleksi | Deskripsi |
|---|---|
| `users/{uid}` | Profil pengguna: `name`/`nama`, `email`, `nim`, `whatsapp`, `role` (`mahasiswa` / `panitia` / `admin`), `activeEventId`, `favoriteEventIds`, `photoUrl`, `fcmToken`. |
| `users/{uid}/notifications/{id}` | Notifikasi in-app: `title`, `body`, `type`, `tag`, `eventId`, `isRead`, `isCancelled`, `createdAt`. |
| `pengajuan_events/{id}` | Pengajuan event dari mahasiswa: data event, `posterUrl`, `proposalUrl`, `status` (`PENDING` / `APPROVED` / `REJECTED`), `rejectionReason`, `reviewedAt`, `reviewedBy`, `eventId`. |
| `events/{id}` | Event yang sudah disetujui dan tayang: `pengajuanId`, `ownerId`, `title`, `category`, `organizer`, `venue`/`location`, `startDate`, `startTime`, `endTime`, `registrationOpen`, `registrationClose`, `registrationUrl`, `requirements`, `contactName`, `contactPhone`, `posterUrl`, `proposalUrl`, `status`, `description`/`deskripsi`. |

Aturan role:

- Setiap panitia hanya memegang **satu event aktif** (`activeEventId`).
- Saat pengajuan disetujui, role pengaju otomatis berubah menjadi `panitia`.
- Setelah event selesai, admin dapat mengubah role panitia kembali menjadi `mahasiswa` melalui menu **Pergantian Role Panitia**.

---

## Backend API

Base URL default: `http://localhost:3000`

| Method | Endpoint | Keterangan |
|---|---|---|
| `GET` | `/health` | Mengecek status layanan. |
| `POST` | `/api/upload/pengajuan` | Upload poster dan proposal pengajuan. Membutuhkan header `Authorization: Bearer <Firebase ID Token>` milik akun dengan role `mahasiswa`. |

Ketentuan `POST /api/upload/pengajuan`:

- `multipart/form-data` dengan field `poster` (JPG/PNG) dan `proposal` (PDF), masing-masing maksimal 10 MB.
- Validasi dilakukan berdasarkan MIME type dan magic bytes file.
- Mengembalikan `posterId`, `proposalId`, `posterPath`, dan `proposalPath` yang kemudian disimpan ke dokumen pengajuan.
- Jika upload proposal gagal, poster yang sudah terunggah akan dihapus kembali.

---

## Cara Menjalankan

### Prasyarat

- Android Studio versi terbaru (mendukung AGP 9.x dan compileSdk 37)
- JDK sesuai toolchain Gradle proyek (lihat `gradle/gradle-daemon-jvm.properties`)
- Android SDK 37
- Node.js (untuk backend)
- Akun/proyek Firebase dengan Authentication (Google), Cloud Firestore, dan Cloud Messaging aktif
- Proyek Supabase dengan bucket Storage (default: `eventra-poster`)

### 1. Menjalankan Aplikasi Android

1. Buka folder root proyek di Android Studio.
2. Pastikan file `google-services.json` dari proyek Firebase tersedia di modul `admin` dan `mahasiswa`.
3. Pastikan konfigurasi Supabase pada `mahasiswa/src/main/java/com/wanda0002/mobpro2m/data/EventraApiConfig.kt` sesuai dengan proyek Supabase kamu.
4. Siapkan user admin di Firestore: buat dokumen `users/{uid}` dengan field `role: "admin"` untuk akun Google yang akan mengakses aplikasi admin.
5. Build atau jalankan modul:
   - `mahasiswa` — aplikasi mahasiswa & panitia (`org.d3ifcool.eventra`)
   - `admin` — aplikasi admin (`org.d3ifcool.eventra.admin`)

Contoh build via terminal:

```bash
# Windows
.\gradlew.bat :mahasiswa:assembleDebug
.\gradlew.bat :admin:assembleDebug

# macOS / Linux
./gradlew :mahasiswa:assembleDebug
./gradlew :admin:assembleDebug
```

### 2. Menjalankan Backend (Opsional)

```bash
cd backend
npm install
```

Buat file `backend/.env`:

```env
SUPABASE_URL=https://<project-id>.supabase.co
SUPABASE_SECRET_KEY=<supabase-service-key>
SUPABASE_BUCKET=eventra-poster
PORT=3000
```

Letakkan file kredensial Firebase service account di `backend/serviceAccountKey.json`, lalu jalankan:

```bash
node index.js
```

> File `serviceAccountKey.json` dan `.env` sudah termasuk dalam `.gitignore` backend dan tidak boleh di-commit.

### Catatan Keamanan

- Jangan membagikan atau meng-commit kredensial sensitif (service account, secret key, server key FCM).
- Konfigurasi yang saat ini ditulis langsung di kode aplikasi (seperti `EventraApiConfig.kt`) sebaiknya dipindahkan ke `local.properties`/`BuildConfig` atau environment variable sebelum rilis produksi.
- Batasi aturan keamanan Firestore dan Supabase Storage sesuai role pengguna.

---

## Rencana Pengembangan

Fitur berikut belum diimplementasikan pada versi saat ini dan dapat dikembangkan selanjutnya:

- Manajemen peserta event di dalam aplikasi
- Pendaftaran event internal dengan tiket dan QR Code
- Presensi peserta dan penerbitan sertifikat
- Manajemen kategori event oleh admin
- Monitoring pendaftaran dan analitik event yang lebih lengkap
- Halaman manajemen pengguna yang lebih menyeluruh di aplikasi admin

---

## Tim Pengembang

| NIM | Nama | Username GitHub |
|---|---|---|
| 607062400020 | Mohammad Rasya Maessa Nugraha | Rashyyy |
| 607062430002 | Wanda Margaretha Ujung | wandaujung |
| 607062400075 | Nahlul Jamil Azrirrahman | NahlulJamil |
