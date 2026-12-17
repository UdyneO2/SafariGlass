# Rencana varian GeckoView

Tujuan: satu varian Peramban yang membawa mesin Firefox (GeckoView) sendiri, sehingga tidak bergantung pada Android System WebView di HP. Varian WebView yang sekarang tetap ada.

## Kenapa pemisahan ABI baru berarti di sini

Aplikasi sekarang tidak punya pustaka native, jadi APK untuk arm64, armv7, dan x86 isinya sama. GeckoView membawa pustaka native besar (kira-kira 60 sampai 80 MB per ABI), jadi di varian ini APK dipisah per ABI: `arm64-v8a`, `armeabi-v7a`, dan `x86_64`. Hampir semua HP baru memakai arm64-v8a.

## Bentuk build

- Dimensi flavor `engine`: `webview` (seperti sekarang) dan `gecko`.
- `gecko` menambah `org.mozilla.geckoview:geckoview` dan mengaktifkan `splits.abi` tanpa APK universal.
- Kode bersama tetap di `src/main`. Kode yang menyentuh mesin pindah ke `src/webview` dan `src/gecko`, di balik satu antarmuka.
- CI membuat artifact `peramban-webview-release` dan `peramban-gecko-<abi>-release`.

## Antarmuka mesin

Hanya 11 tempat di luar `WebController` yang menyentuh `WebView` langsung, jadi batasnya jelas. Antarmuka `PageEngine` memuat:

| Kebutuhan UI | WebView | GeckoView |
|---|---|---|
| View untuk Compose | `WebView` | `GeckoView` |
| Muat, muat ulang, maju, mundur | `loadUrl`, `reload`, `goBack` | `GeckoSession.loadUri`, `reload`, `goBack` |
| Progres, judul, alamat, ikon | `WebViewClient`, `WebChromeClient` | `ProgressDelegate`, `ContentDelegate`, `NavigationDelegate` |
| Cari di halaman | `findAllAsync` | `SessionFinder` |
| Izin kamera, mikrofon, lokasi | `onPermissionRequest` | `PermissionDelegate` |
| Unduhan | `DownloadListener` | `ContentDelegate.onExternalResponse` |
| Layar penuh video | `onShowCustomView` | `ContentDelegate.onFullScreen` |
| Tab private | `PrivateProfile` (WebView profile) | `GeckoSessionSettings.usePrivateMode` |
| DNS over HTTPS | `ProxyController` + proxy lokal | `GeckoRuntimeSettings` (TRR) |
| Tema gelap halaman | `forceDark` | `GeckoRuntimeSettings.preferredColorScheme` |

## Fitur yang berubah di varian gecko

| Fitur | Nasibnya |
|---|---|
| Pemblokir pelacak | Diganti Enhanced Tracking Protection bawaan Gecko |
| Pemblokir iklan | Butuh WebExtension (misalnya uBlock Origin), karena Gecko tidak punya `shouldInterceptRequest` |
| Userscript | Lewat WebExtension kecil milik Peramban yang menyuntikkan skrip, bukan `addDocumentStartJavaScript` |
| Sumber media (sniffer) | Lewat `webRequest` di WebExtension yang sama |
| Halaman tersimpan (MHTML) | `saveWebArchive` tidak ada di Gecko. Perlu cara lain atau ditiadakan di varian ini |
| Mode baca | Gecko punya reader mode bawaan, jadi skrip sendiri tidak dipakai |
| Mode desktop, terjemah, isi akun | Tetap bisa: user agent lewat `GeckoSessionSettings`, sisanya lewat JavaScript |
| PiP, audio latar | Tetap bisa, tapi `PlayableWebView` tidak berlaku. Gecko memutar media di prosesnya sendiri |

## Tahapan

1. Pisahkan `PageEngine` dari kode bersama dan pindahkan implementasi WebView ke `src/webview`. Hasilnya harus berperilaku sama seperti sekarang.
2. Tambah flavor `gecko` dengan sesi, navigasi, progres, tab private, dan unduhan. Belum ada ekstensi.
3. WebExtension Peramban: userscript, sumber media, dan pemblokir iklan.
4. Pemisahan ABI, workflow CI per varian, dan ukuran APK.

Kode Compose dan Gecko hanya dikompilasi oleh CI, jadi setiap tahap dikirim sebagai satu zip lalu diperbaiki dari log CI.

## Status

Tahap 1 selesai: `browser/PageEngine.kt` adalah antarmuka mesin halaman. `WebController` mengimplementasikannya, dan semua kode di luar paket mesin (tab, layar, cari di halaman, simpan halaman, PiP, pemutar luar, thumbnail) hanya memakai `PageEngine`. Tahap 2 tinggal menulis `GeckoController : PageEngine`.

Tahap 2 ditulis: flavor `webview` dan `gecko` (dimensi `engine`), `createEngine()` per flavor, `GeckoController` di `src/gecko`. Versi GeckoView ada di `gradle/libs.versions.toml` (`geckoview`); ganti bila repositori Mozilla tidak punya versi itu. Fitur yang butuh JavaScript dari aplikasi (userscript, sumber media, reader, autofill, PiP, terjemah) dan simpan halaman belum jalan di Gecko sampai tahap 3.

Tahap 4 ditulis: `splits.abi` menghasilkan APK arm64-v8a, armeabi-v7a dan x86_64 tanpa universal, aktif hanya dengan `-PabiSplit=true`. CI membangun webview dulu, lalu gecko dengan properti itu.
