# Kickoff

Aplikasi Android untuk melihat jadwal, skor live, klasemen, dan channel siaran pertandingan sepak bola.
Datanya diambil dari API milik sendiri: [`darulkirom/jadwal-bola-api`](https://github.com/darulkirom/jadwal-bola-api).

- Paket: `id.kickoff.app`
- Bahasa UI: Indonesia
- Build: GitHub Actions saja (tidak perlu Android Studio)
- Penandatanganan: kunci tes AOSP (`testkey`)

> Dokumen ini dipakai sebagai catatan keputusan sekaligus papan progres. Centang diperbarui setiap kali satu bagian selesai dan build-nya hijau.

## Unduh

APK bertanda tangan ada di halaman [Releases](https://github.com/darulkirom/kickoff-app/releases) (per tag `v*`) dan di artifact `Kickoff-apk` pada tiap run [Actions](https://github.com/darulkirom/kickoff-app/actions). Butuh Android 12 atau lebih baru.

## Keputusan

| Topik | Pilihan |
|---|---|
| Nama aplikasi | **Kickoff** |
| Min SDK / target | Android 12 (API 31) / API 35 |
| UI | Jetpack Compose + Material 3 |
| Gaya tema | Dapat dipilih di Pengaturan: **Material You dinamis**, **Dark stadium neon**, **Scoreboard retro** |
| Mode warna | Terang / Gelap / Ikut sistem (dikombinasikan dengan gaya tema) |
| Navigasi | Bottom bar 4 tab (Jadwal, Live, Klasemen, Favorit); Cari dan Pengaturan lewat ikon di pojok atas |
| DI | Hilt |
| Jaringan | Retrofit + OkHttp + kotlinx-serialization |
| Database lokal | Room (cache offline-first) |
| Pengaturan | DataStore (Preferences) |
| Gambar | Coil |
| Latar belakang | WorkManager (sinkron + pengingat kickoff) |
| Cakupan liga | Semua liga yang disediakan API (43 liga dan turnamen); bisa disaring di Pengaturan |
| Repo | Publik, `darulkirom/kickoff-app` |
| CI | Uji unit + build tiap push; release otomatis saat tag `v*` |
| Signing | AOSP `testkey` (`pk8` + `x509.pem`) lewat `apksigner` |

### Fitur

- Jadwal per tanggal dengan filter liga, dikelompokkan per liga, jam kickoff mengikuti zona waktu pilihan
- Live score dengan menit berjalan (HT/FT) dan refresh otomatis tiap 30 detik saat layar terbuka
- Klasemen per liga
- Detail tim: laga mendatang dan hasil terakhir
- Favorit tim dan liga, plus pengingat kickoff lewat notifikasi (manual per laga, otomatis untuk laga favorit)
- Info channel TV/streaming Indonesia per laga
- Pencarian tim dan liga
- Bagikan jadwal hari itu, satu laga, atau laga sebuah tim sebagai teks
- Pengaturan: gaya tema, mode terang/gelap, zona waktu (WIB/WITA/WIT/ikut perangkat), format jam 24/12, liga yang ditampilkan, interval refresh, jeda pengingat, hapus cache

Tidak masuk versi pertama: widget layar utama.

## Sumber data

Base URL: `https://bola.catatan.dpdns.org`

| Endpoint | Dipakai untuk |
|---|---|
| `GET /matches?from=&to=&league=&team=&status=&tz=&limit=` | Jadwal, skor, menit live, channel |
| `GET /leagues` | Daftar liga, logo, channel |
| `GET /standings?league=eng.1` | Klasemen |
| `GET /teams?league=` | Daftar tim dan logo (pencarian) |

Waktu laga disimpan sebagai UTC lalu diubah ke zona pilihan di sisi aplikasi.

## Arsitektur

Mengikuti panduan arsitektur aplikasi Android: UI layer (Compose + ViewModel + UiState) dan data layer (Repository + sumber lokal/remote), dengan pola offline-first: UI selalu membaca dari Room, sinkronisasi mengisi Room.

```
app/src/main/kotlin/id/kickoff/app/
  data/remote/   Retrofit API + DTO
  data/local/    Room (entity, DAO, database)
  data/prefs/    DataStore pengaturan
  data/repo/     Repository, direktori tim
  di/            modul Hilt
  ui/theme/      3 gaya tema x terang/gelap
  ui/...         layar (jadwal, live, klasemen, favorit, pengaturan, cari, detail tim)
  work/          SyncWorker, ReminderWorker, notifikasi
  util/          waktu, share
```

## Build dan signing

1. Workflow `build.yml` memasang JDK 17 + Gradle, menjalankan uji unit, lalu `assembleRelease`.
2. APK `unsigned` di-`zipalign`, lalu ditandatangani `apksigner` dengan kunci AOSP `testkey` (v1 + v2 + v3) dari folder `signing/`.
3. APK diverifikasi (`apksigner verify --print-certs`) dan diunggah sebagai artifact `Kickoff-apk`.
4. Saat tag `v*` didorong, APK yang sama dilampirkan ke GitHub Release.

Catatan: `testkey` adalah kunci uji AOSP yang **publik**. Karena itu berkas kunci aman disimpan di repo, tapi siapa pun bisa menandatangani APK dengan kunci yang sama. Cocok untuk pemakaian pribadi atau sideload; tidak untuk Google Play.

## Progres

### Fase 0: Persiapan
- [x] Pelajari dokumentasi developer.android.com yang relevan
- [x] Putuskan nama, desain, data, fitur, navigasi, stack, signing, CI
- [x] Cek API `jadwal-bola-api` dan format JSON-nya
- [x] Buat repo dan README ini

### Fase 1: Fondasi build
- [x] Gradle (settings, version catalog, modul `app`)
- [x] Manifest, nama app, ikon adaptif
- [x] Berkas kunci AOSP `testkey` di `signing/`
- [x] Workflow CI: build, zipalign, apksigner, verifikasi, artifact
- [x] **Build hijau pertama** (kerangka kosong)

### Fase 2: Data
- [x] DTO + Retrofit `KickoffApi`
- [x] Room: entity, DAO, database (laga, liga, klasemen, favorit, pengingat)
- [x] DataStore: pengaturan
- [x] Repository + modul Hilt
- [x] Pemetaan DTO ke entity ke UI model, penanganan waktu UTC ke zona pilihan

### Fase 3: Tema
- [x] Material You dinamis
- [x] Dark stadium neon
- [x] Scoreboard retro (tipografi mono)
- [x] Mode terang/gelap/ikut sistem

### Fase 4: Layar
- [x] Kerangka navigasi + bottom bar
- [x] Jadwal (strip tanggal, filter liga, grup per liga)
- [x] Kartu laga (logo, skor, menit, channel) + dialog aksi laga
- [x] Live
- [x] Klasemen
- [x] Detail tim
- [x] Favorit
- [x] Pencarian
- [x] Pengaturan (semua opsi)
- [x] Bagikan jadwal

### Fase 5: Latar belakang
- [x] SyncWorker berkala sesuai interval pilihan (minimum 15 menit, batas WorkManager)
- [x] Refresh otomatis di layar Live
- [x] Saluran notifikasi + izin `POST_NOTIFICATIONS`
- [x] Pengingat kickoff untuk laga favorit

### Fase 6: Polesan
- [x] State kosong, loading, error
- [x] Uji unit untuk pemetaan waktu dan status
- [ ] Aksesibilitas lanjutan (ukuran sentuh, label ikon teks)
- [ ] Aturan R8/ProGuard dan mengaktifkan minify (ditunda: belum bisa diuji jalan di perangkat dari CI)

### Fase 7: Rilis
- [ ] Tag `v0.1.0` dan GitHub Release dengan APK bertanda tangan

## Catatan

- Build lokal tidak diperlukan; semua build lewat GitHub Actions.
- Pengingat memakai WorkManager sehingga waktunya tidak presisi sampai detik (bisa meleset beberapa menit saat hemat baterai).
- Aplikasi belum diuji jalan di perangkat dari sisi pengembang (hanya lolos kompilasi, uji unit, dan penandatanganan di CI); laporkan masalah lewat Issues.
- Versi library dipilih yang stabil dan teruji bersama (AGP, Kotlin, KSP, Hilt, Compose BOM). Ubah di `gradle/libs.versions.toml`.
