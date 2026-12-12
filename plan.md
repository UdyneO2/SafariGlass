# Rencana: Browser Android bergaya Safari (Jetpack Compose)

Sumber desain: Figma "iOS Browser UI Kits (Safari & Chrome)", file key `X3qqQBVXcLSaurC1lvgXZx`.

## 1. Keputusan yang sudah disepakati
| # | Keputusan |
|---|---|
| 1 | Browser sungguhan: UI Compose, isi halaman dimuat `WebView` |
| 2 | Safari dulu (light dan dark), Chrome menyusul |
| 3 | Project Gradle lengkap dan workflow GitHub Actions untuk APK |
| 4 | Status bar, keyboard, dan share sheet memakai bawaan Android |
| 5 | Ikon open-source yang paling mirip, nama aplikasi sendiri, logo pihak ketiga diganti placeholder |
| 6 | Base width 393 (sesuai frame Figma) |

## 2. Usulan yang belum dikonfirmasi
| # | Usulan |
|---|---|
| A | History, bookmark, reading list, dan daftar tab disimpan lokal (Room); setelan di DataStore |
| B | Teks yang bukan URL dicari lewat Google, bisa diganti di setelan |
| C | Mode private tidak menulis history; cookie dan cache dipisah jika perangkat mendukung profil WebView, jika tidak, dihapus saat tab private ditutup |
| D | Package sementara `com.udyne.browser`, minSdk 26 |
| E | Tanpa iCloud Tabs, Shared with You, dan sinkronisasi (tidak ada padanan lokal) |

## 3. Layar Safari (dari nama frame Figma)
- Start page, Customize Start Page
- Browsing: URL bar normal, mengecil saat scroll, multi tab, private
- Tab overview: satu tab, banyak tab, tab groups, private tanpa tab
- Bookmarks: daftar, edit, edit folder
- Reading list: kosong, berisi, mode pilih
- History: daftar, edit, hapus history
- Share: memakai share sheet Android (keputusan 4); aksi khusus browser masuk menu sendiri

## 4. Arsitektur
- Satu modul `app`, paket per fitur: `theme`, `components`, `browser`, `tabs`, `library`, `data`
- MVVM: `ViewModel` + `StateFlow`, repository di atas Room dan DataStore
- `rememberSaveable` untuk state UI sementara; data penting di `ViewModel`/database
- Komposable maksimal 50 baris
- Token warna, teks, dan ukuran diambil dari Figma per frame

## 5. Tahapan
| Tahap | Isi | Selesai jika |
|---|---|---|
| 0 | Kerangka project, tema, ikon, workflow | APK kosong berhasil dibangun |
| 1 | URL bar, toolbar, `WebView` | Bisa buka situs, back, forward, muat ulang |
| 2 | Start page | Sama dengan frame light dan dark |
| 3 | Tab dan mode private | Buat, pindah, tutup tab; data bertahan setelah restart |
| 4 | Bookmarks, reading list, history | Tambah, edit, hapus berfungsi |
| 5 | Poles: animasi, sheet, menu, tablet | Dicek di layar kecil, 393dp, dan tablet |
| 6 | Chrome | Rencana terpisah |

## 6. Verifikasi dan batasan
- Lingkungan kerja Claude tidak bisa mengunduh Android SDK dan Gradle dependencies, jadi build dilakukan di GitHub Actions. Log error dikirim balik untuk diperbaiki.
- Tampilan dicocokkan lewat screenshot dari perangkat Anda terhadap frame Figma.
- Kode sebelumnya (`BrowserUI-Compose.zip`) disusun tanpa melihat desain; tidak dipakai sebagai dasar tampilan.
