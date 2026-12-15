# Peramban

Browser Android (Jetpack Compose + WebView) dengan UI bergaya Safari. Rencana lengkap ada di `plan.md`.

## Build
- GitHub: push isi folder ini ke repo (termasuk `.github`), buka tab Actions, unduh artifact `peramban-debug`.
- Lokal: buka di Android Studio, atau jalankan `bash gradlew assembleDebug` (JDK 17, Android SDK 36).

## Status: versi 1.2
- 1.2: perbaikan crash saat membuka Bookmark dari halaman web (animasi tidak lagi menyentuh WebView) dan rotasi video layar penuh; latar gradasi lembut; info pengembang di Tentang; R8 dimatikan.
- 1.2: layar "Halaman" (Bookmark, Halaman tersimpan, Riwayat); simpan halaman untuk offline; akun tersimpan dengan ekspor/impor terenkripsi; hapus data per jenis; pemutar video luar.
- Pengaturan dirombak ringkas (kartu kaca tipis): tab Utama (pintasan 2×2 + accordion tertutup), Tampilan (pratinjau Beranda/Jelajah, bilah Bawah/Ringkas/Atas, skala teks), Mesin (chip, Tentang); kolom pencarian menyaring judul.
- Userscript (Mesin > Userscript): skrip JavaScript sendiri per pola situs, tanpa GM_*. Extension Chrome tidak didukung: Android WebView tidak punya sistem extension.
- Tahap 0-2: kerangka, tema, URL bar, toolbar, WebView, start page (Favorit dan Atur Halaman Awal).
- Pemblokir pelacak dasar dan Laporan Privasi; bisa dimatikan lewat menu AA.
- Pengaturan situs (menu AA): JavaScript, pop-up, pindah situs, aplikasi lain, lokasi, kamera, mikrofon, unduhan; mode desktop; hapus data.
- Bar bawah berubah menjadi pill melayang saat halaman di-scroll.
- Multi-tab, tab private, pratinjau tab; tab biasa dipulihkan saat dibuka lagi.
- DNS over HTTPS (Pengaturan > Umum > Lainnya) lewat proxy lokal di dalam aplikasi.
- Bookmark (gabung dengan favorit) bisa ditambah, diedit, digeser, dihapus; 8 pertama tampil di halaman awal.
- History lokal 90 hari dengan pencarian; tab private tidak dicatat.
- Unduhan multipart (default 8, maksimal 25 bagian), 1-5 file bersamaan (default 3), jeda/lanjut, unduh banyak, notifikasi. Android 10+ menyimpan ke folder Download; di bawahnya ke folder aplikasi.
- Pengaturan empat tab liquid glass (library `backdrop`): Umum, Tampilan, Lanjutan, Tentang. Bookmark, Riwayat, dan Unduhan punya layar sendiri.
- Tema, bahasa (Indonesia/English), dan orientasi bisa dipilih. HTTP ditahan kecuali diizinkan.
- Login situs tersimpan lewat cookie; kata sandi lewat pengisi otomatis Android.
- Halaman memenuhi layar; bar melayang di atasnya.
- Bar bawah berbahan "liquid glass": buram dan bias tepi di atas halaman awal (Android 12+/13+); di atas halaman web warna buram tanpa blur agar WebView tidak berkedip.
- Video halaman bisa layar penuh (lanskap, bar sistem disembunyikan, tombol kembali untuk keluar).
- Tombol kembali: mundur, lalu halaman awal, lalu tekan dua kali untuk keluar. Menu AA punya Layar penuh.
- Privasi (Jangan lacak, blokir WebRTC lewat skrip), pilihan mesin pencari dan user agent, serta lokasi unduhan.
- Ikon aplikasi adaptive (kompas).
- Ikon bookmark bisa diganti teks/emoji atau gambar.
- Mode dev tersembunyi: ketuk nomor versi 7x di Tentang untuk membuka Log. CI juga membuat APK release (lebih mulus daripada debug).
- Kode Android dan Compose dikompilasi oleh CI (Android SDK); di sini hanya logika murni yang diuji di JVM.

### Ditambahkan setelah 1.2

- Gaya bilah Ringkas: tombol Aa bulat, pill alamat, tombol muat ulang bulat, semuanya kaca.
- Latar beranda memenuhi seluruh layar. Bilah bawah pengaturan lebih kecil, dengan tab Umum, Tampilan, Engine, dan Lainnya.
- HTTP diizinkan secara bawaan. Ikon aplikasi memakai PNG biasa.
- Userscript: mengetuk tautan `.user.js` (Greasy Fork dan sejenisnya) membuka dialog pasang. Tersedia GM_addStyle, GM_getValue, GM_setValue, GM_log.
- Tarik untuk muat ulang, cari di halaman, Tutup semua tab, halaman error dengan tombol Buka halaman tersimpan, menu tekan-lama pada tautan dan gambar.
- Browser utama: menerima tautan http dan https dari aplikasi lain.
- Isi akun otomatis dari menu AA (meminta kunci layar), daftar akun juga dikunci.
- Mode desktop per situs. Mode baca.

## Catatan
- HTTP tanpa enkripsi diizinkan agar situs lama bisa dibuka; ikon gembok hanya muncul untuk HTTPS.
- Font Inter (OFL) dan ikon Lucide (ISC); lisensi di folder `licenses`.
