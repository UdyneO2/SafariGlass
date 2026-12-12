# Peramban

Browser Android (Jetpack Compose + WebView) dengan UI bergaya Safari. Rencana lengkap ada di `plan.md`.

## Build
- GitHub: push isi folder ini ke repo (termasuk `.github`), buka tab Actions, unduh artifact `peramban-debug`.
- Lokal: buka di Android Studio, atau jalankan `bash gradlew assembleDebug` (JDK 17, Android SDK 36).

## Status
- Tahap 0-2: kerangka, tema, URL bar, toolbar, WebView, start page (Favorit dan Atur Halaman Awal).
- Pemblokir pelacak dasar dan Laporan Privasi; bisa dimatikan lewat menu AA.
- Bar bawah berubah menjadi pill melayang saat halaman di-scroll.
- Tombol bookmark dan tab masih nonaktif (tahap 3 dan 4).
- Belum pernah dikompilasi dengan Android SDK. Hanya tes `AddressResolver` yang sudah dijalankan.

## Catatan
- HTTP tanpa enkripsi diizinkan agar situs lama bisa dibuka; ikon gembok hanya muncul untuk HTTPS.
- Font Inter (OFL) dan ikon Lucide (ISC); lisensi di folder `licenses`.
