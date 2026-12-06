# Kickoff

Aplikasi Android untuk melihat jadwal, skor live, klasemen, dan channel siaran pertandingan sepak bola.
Datanya diambil dari API milik sendiri: [`darulkirom/jadwal-bola-api`](https://github.com/darulkirom/jadwal-bola-api).

- Paket: `id.kickoff.app`
- Bahasa UI: Indonesia
- Build: GitHub Actions saja (tidak perlu Android Studio)
- Penandatanganan: kunci tes AOSP (`testkey`)

> Dokumen ini dipakai sebagai catatan keputusan sekaligus papan progres. Centang diperbarui setiap kali satu bagian selesai dan build-nya hijau.

## Keputusan

| Topik | Pilihan |
|---|---|
| Nama aplikasi | **Kickoff** |
| Min SDK / target | Android 12 (API 31) / API 35 |
| UI | Jetpack Compose + Material 3 |
| Gaya tema | Dapat dipilih di Pengaturan: **Material You dinamis**, **Dark stadium neon**, **Scoreboard retro** |
| Mode warna | Terang / Gelap / Ikut sistem (dikombinasikan dengan gaya tema) |
| Navigasi | Bottom bar 4 tab (Jadwal, Live, Klasemen, Favorit); Pengaturan lewat ikon di pojok atas |
| DI | Hilt |
| Jaringan | Retrofit + OkHttp + kotlinx-serialization |
| Database lokal | Room (cache offline-first) |
| Pengaturan | DataStore (Preferences) |
| Gambar | Coil |
| Latar belakang | WorkManager (sinkron + pengingat kickoff) |
| Cakupan liga | Semua liga yang disediakan API (43 liga dan turnamen); bisa disaring di Pengaturan |
| Repo | Publik, `darulkirom/kickoff-app` |
| CI | Build tiap push; release otomatis saat tag `v*` |
| Signing | AOSP `testkey` (`pk8` + `x509.pem`) lewat `apksigner` |

### Fitur

- Jadwal per tanggal dengan filter liga, dikelompokkan per liga, jam kickoff mengikuti zona waktu pilihan
- Live score dengan menit berjalan (HT/FT) dan refresh otomatis
- Klasemen per liga, termasuk zona Champions/Europa/degradasi
- Detail tim: riwayat dan jadwal laga tim
- Favorit tim dan liga, plus pengingat kickoff lewat notifikasi
- Info channel TV/streaming Indonesia per laga (Vidio, SCTV, beIN, dan lainnya)
- Pencarian tim dan liga
- Bagikan jadwal laga sebagai teks
- Pengaturan: gaya tema, mode terang/gelap, zona waktu (WIB/WITA/WIT/ikut perangkat), format jam 24/12, liga yang ditampilkan, interval refresh, hapus cache

Tidak masuk versi pertama: widget layar utama.

## Sumber data

Base URL: `https://bola.catatan.dpdns.org`

| Endpoint | Dipakai untuk |
|---|---|
| `GET /matches?date=&league=&team=&status=&from=&to=&tz=7&limit=` | Jadwal, skor, menit live, channel |
| `GET /leagues` | Daftar liga, logo, channel |
| `GET /standings?league=eng.1` | Klasemen |
| `GET /teams?league=` | Daftar tim dan logo |
| `GET /status` | Kesehatan sinkronisasi per liga (dipakai di layar Pengaturan > Tentang) |

Semua respons dibungkus `{ "data": [...] }`, kecuali `/standings` yang berisi `groups[].rows[]`.
Respons di-cache di sisi server (30 detik untuk `/matches`, 5 menit untuk `/leagues` dan `/standings`).

## Arsitektur

Mengikuti panduan arsitektur aplikasi Android: UI layer (Compose + ViewModel + UiState) dan data layer (Repository + sumber lokal/remote), dengan pola offline-first: UI selalu membaca dari Room, sinkronisasi mengisi Room.

```
app/src/main/kotlin/id/kickoff/app/
  data/remote/   Retrofit API + DTO
  data/local/    Room (entity, DAO, database)
  data/prefs/    DataStore pengaturan
  data/repo/     Repository
  di/            modul Hilt
  ui/theme/      3 gaya tema x terang/gelap
  ui/...         layar (jadwal, live, klasemen, favorit, pengaturan, cari, detail tim)
  work/          SyncWorker, ReminderWorker, notifikasi
  util/          waktu, share
```

## Build dan signing

1. Workflow `build.yml` memasang JDK 17 + Gradle, lalu menjalankan `assembleRelease`.
2. APK `unsigned` di-`zipalign`, lalu ditandatangani `apksigner` dengan kunci AOSP `testkey` (v1 + v2 + v3) dari folder `signing/`.
3. APK diverifikasi (`apksigner verify --print-certs`) dan diunggah sebagai artifact `Kickoff-apk`.
4. Saat tag `v*` didorong, APK yang sama dilampirkan ke GitHub Release.

Catatan: `testkey` adalah kunci uji AOSP yang **publik**. Karena itu berkas kunci aman disimpan di repo, tapi siapa pun bisa menandatangani APK dengan kunci yang sama. Cocok untuk pemakaian pribadi atau sideload; tidak untuk Google Play.

Sumber kunci: `android.googlesource.com/platform/build/+/refs/heads/main/target/product/security/`.

## Progres

### Fase 0: Persiapan
- [x] Pelajari dokumentasi developer.android.com yang relevan (Compose, arsitektur, background work, signing)
- [x] Putuskan nama, desain, data, fitur, navigasi, stack, signing, CI
- [x] Cek API `jadwal-bola-api` dan format JSON-nya
- [x] Buat repo dan README ini

### Fase 1: Fondasi build
- [ ] Gradle (settings, version catalog, modul `app`)
- [ ] Manifest, nama app, ikon adaptif
- [ ] Berkas kunci AOSP `testkey` di `signing/`
- [ ] Workflow CI: build, zipalign, apksigner, verifikasi, artifact
- [ ] **Build hijau pertama** (kerangka kosong)

### Fase 2: Data
- [ ] DTO + Retrofit `KickoffApi`
- [ ] Room: entity, DAO, database (laga, liga, klasemen, favorit, pengingat)
- [ ] DataStore: pengaturan
- [ ] Repository + modul Hilt
- [ ] Pemetaan DTO ke entity ke UI model, penanganan waktu UTC ke zona pilihan

### Fase 3: Tema
- [ ] Material You dinamis (+ fallback palet)
- [ ] Dark stadium neon
- [ ] Scoreboard retro (tipografi mono)
- [ ] Mode terang/gelap/ikut sistem

### Fase 4: Layar
- [ ] Kerangka navigasi + bottom bar
- [ ] Jadwal (strip tanggal, filter liga, grup per liga)
- [ ] Kartu laga (logo, skor, menit, channel)
- [ ] Live
- [ ] Klasemen
- [ ] Detail tim
- [ ] Favorit
- [ ] Pencarian
- [ ] Pengaturan (semua opsi)
- [ ] Bagikan jadwal

### Fase 5: Latar belakang
- [ ] SyncWorker berkala sesuai interval pilihan
- [ ] Refresh otomatis di layar Live
- [ ] Saluran notifikasi + izin `POST_NOTIFICATIONS`
- [ ] Pengingat kickoff untuk laga favorit

### Fase 6: Polesan
- [ ] State kosong, loading, error, offline
- [ ] Aksesibilitas (content description, ukuran sentuh)
- [ ] Uji unit untuk pemetaan waktu dan penyaringan
- [ ] Aturan R8/ProGuard dan mengaktifkan minify

### Fase 7: Rilis
- [ ] Tag `v0.1.0` dan GitHub Release dengan APK bertanda tangan

## Catatan

- Build lokal tidak diperlukan; semua build lewat GitHub Actions.
- Versi library dipilih yang stabil dan teruji bersama (AGP, Kotlin, KSP, Hilt, Compose BOM). Ubah di `gradle/libs.versions.toml`.
