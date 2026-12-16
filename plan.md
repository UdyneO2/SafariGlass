# Rencana: browser Android bergaya Safari (Jetpack Compose)

Sumber desain: Figma "iOS Browser UI Kits (Safari & Chrome)", file key `X3qqQBVXcLSaurC1lvgXZx`. Fitur yang sudah jadi tercatat di `README.md`.

## 1. Keputusan awal

| # | Keputusan |
|---|---|
| 1 | Browser sungguhan: UI Compose, isi halaman dimuat `WebView` |
| 2 | Safari dulu (light dan dark), Chrome menyusul |
| 3 | Project Gradle lengkap dan workflow GitHub Actions untuk APK |
| 4 | Status bar, keyboard, dan share sheet memakai bawaan Android |
| 5 | Ikon open-source yang paling mirip, nama aplikasi sendiri, logo pihak ketiga diganti placeholder |
| 6 | Base width 393 sesuai frame Figma |

## 2. Usulan awal dan hasilnya

| # | Usulan | Hasil |
|---|---|---|
| A | History, bookmark, dan daftar tab disimpan lokal dengan Room, setelan di DataStore | Setelan di DataStore. Riwayat, bookmark, akun, dan unduhan disimpan di file teks sendiri, tanpa Room |
| B | Teks yang bukan URL dicari lewat Google, bisa diganti | Jadi: mesin pencari bisa dipilih di Pengaturan > Engine |
| C | Mode private tidak menulis riwayat, dan cookie dipisah bila WebView mendukung profil | Jadi. Bila tidak didukung, cookie dihapus saat tab private terakhir ditutup |
| D | Package `com.udyne.browser`, minSdk 26 | Jadi |
| E | Tanpa iCloud Tabs, Shared with You, dan sinkronisasi | Tetap. Pengganti lokalnya ekspor dan impor akun terenkripsi |

Reading list digantikan oleh Halaman tersimpan yang bisa dibuka offline.

## 3. Arsitektur

- Satu modul `app`, paket per fitur, misalnya `browser`, `tabs`, `settings`, `download`, `accounts`, `userscript`, `site`, dan `data`.
- MVVM: `ViewModel` dengan `StateFlow`, repository di atas DataStore dan file lokal.
- `rememberSaveable` untuk state UI sementara. Data penting disimpan di `ViewModel` atau file.
- Komposable dijaga tidak lebih dari kira-kira 50 baris.
- Logika yang tidak butuh Android dipisah ke file murni supaya bisa diuji di JVM, misalnya aturan iklan, playlist HLS, dan pencocokan akun.
- WebView tidak boleh menerima animasi alpha, geser, atau skala, dan tidak boleh direkam ke backdrop kaca. Keduanya pernah membuat layar berkedip dan diduga memicu crash.

## 4. Tahapan

| Tahap | Isi | Status |
|---|---|---|
| 0 | Kerangka project, tema, ikon, workflow | Selesai |
| 1 | URL bar, toolbar, `WebView` | Selesai |
| 2 | Start page | Selesai, dengan latar gradasi, polos, atau foto |
| 3 | Tab dan mode private | Selesai, termasuk pemulihan tab dan grup tab |
| 4 | Bookmark, halaman tersimpan, riwayat | Selesai, digabung di layar Halaman |
| 5 | Poles: animasi, menu, pengaturan | Berjalan. Pengaturan sudah dirombak ringkas, tablet belum dicek |
| 6 | Tambahan di luar rencana awal | Selesai: unduhan multipart dan HLS, userscript, pemblokir iklan, PiP dan audio latar, terjemah, mode baca, akun |
| 7 | Chrome | Belum, rencana terpisah |

## 5. Berikutnya

- Cek di perangkat nyata untuk hal yang belum pernah dijalankan: rotasi video, halaman offline, impor akun, userscript, PiP, audio latar, dan pemblokir iklan pada situs besar.
- Sinkronisasi antar perangkat lewat berkas cadangan.
- Saran saat mengetik di kolom alamat (riwayat, bookmark, pintasan mesin pencari).
- Tablet dan layar lebar.

## 6. Verifikasi dan batasan

- Lingkungan kerja Claude tidak bisa membangun Android, jadi kompilasi terjadi di GitHub Actions. Log error dari CI dikirim balik untuk diperbaiki.
- Tes JVM hanya mencakup logika murni. Tampilan dicocokkan lewat screenshot dari perangkatmu terhadap frame Figma.
- Kode awal (`BrowserUI-Compose.zip`) disusun tanpa melihat desain dan tidak dipakai sebagai dasar tampilan.
