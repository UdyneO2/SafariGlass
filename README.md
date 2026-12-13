# Peramban

Browser Android (Jetpack Compose + WebView) dengan UI bergaya Safari. Rencana lengkap ada di `plan.md`.

## Build
- GitHub: push isi folder ini ke repo (termasuk `.github`), buka tab Actions, unduh artifact `peramban-debug`.
- Lokal: buka di Android Studio, atau jalankan `bash gradlew assembleDebug` (JDK 17, Android SDK 36).

## Status
- Tahap 0-2: kerangka, tema, URL bar, toolbar, WebView, start page (Favorit dan Atur Halaman Awal).
- Pemblokir pelacak dasar dan Laporan Privasi; bisa dimatikan lewat menu AA.
- Pengaturan situs (menu AA): JavaScript, pop-up, pindah situs, aplikasi lain, lokasi, kamera, mikrofon, unduhan; mode desktop; hapus data.
- Bar bawah berubah menjadi pill melayang saat halaman di-scroll.
- Multi-tab, tab private, pratinjau tab; tab biasa dipulihkan saat dibuka lagi.
- DNS over HTTPS (menu AA, Pengaturan) lewat proxy lokal di dalam aplikasi.
- Favorit bisa ditambah, diedit, digeser, dihapus; ikon diambil dari situsnya.
- Tombol buku membuka daftar favorit. Kontrol, dialog, dan warna mengikuti gaya iOS.
- Bar bawah berbahan "liquid glass": buram dan bias tepi di atas halaman awal (Android 12+/13+); di atas halaman web warna buram tanpa blur agar WebView tidak berkedip.
- Video halaman bisa layar penuh (lanskap, bar sistem disembunyikan, tombol kembali untuk keluar).
- Belum pernah dikompilasi dengan Android SDK. Hanya tes `AddressResolver` yang sudah dijalankan.

## Catatan
- HTTP tanpa enkripsi diizinkan agar situs lama bisa dibuka; ikon gembok hanya muncul untuk HTTPS.
- Font Inter (OFL) dan ikon Lucide (ISC); lisensi di folder `licenses`.
