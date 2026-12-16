# Peramban

Browser Android dengan UI bergaya Safari, dibangun dengan Jetpack Compose dan WebView. Paket `com.udyne.browser`, minSdk 26, bahasa Indonesia dan English. Rencana dan keputusan desain ada di `plan.md`.

## Build

- GitHub: push isi folder ini ke repo (termasuk `.github`), buka tab Actions, lalu unduh artifact `peramban-debug`. CI juga membuat APK release, yang berjalan lebih mulus daripada debug.
- Lokal: buka di Android Studio, atau jalankan `bash gradlew assembleDebug` (JDK 17, Android SDK 36).
- Kode Android dan Compose hanya dikompilasi oleh CI. Di lingkungan pengembangan Claude, yang diuji hanya logika murni di JVM.

## Versi 1.2 dan sesudahnya

### Jelajah

- WebView memenuhi layar, dengan bilah melayang di atasnya. Bilah bawah mengecil jadi pill saat halaman di-scroll.
- Tiga gaya bilah: Bawah, Atas, dan Ringkas (tombol Aa bulat, pill alamat, tombol muat ulang bulat, semuanya kaca). Toolbar bisa diatur sendiri, maksimal beberapa tombol, dan tombol Tab selalu ada.
- Bilah berbahan liquid glass di atas halaman awal (blur dan bias tepi di Android 12 dan 13 ke atas). Di atas halaman web warnanya buram tanpa blur supaya WebView tidak berkedip.
- Tarik ke bawah untuk muat ulang, garis kemajuan memuat, cari di halaman, dan menu tekan-lama pada tautan dan gambar (buka di tab baru, salin, bagikan, simpan gambar).
- Halaman error punya tombol Coba lagi dan, bila ada salinan offline, Buka halaman tersimpan.
- Video bisa layar penuh (lanskap, bar sistem tersembunyi, tombol kembali untuk keluar) dan PiP saat tombol rumah ditekan. Audio bisa terus berjalan di latar dengan notifikasi untuk berhenti. Sebagian situs, termasuk YouTube, tetap bisa menjedanya.
- Tombol kembali mundur dulu, lalu ke halaman awal, lalu perlu ditekan dua kali untuk keluar.
- Mode baca, mode desktop per situs, dan terjemah halaman lewat translate.goog (alamat halaman dikirim ke Google).
- Browser utama: menerima tautan http dan https dari aplikasi lain.

### Tab

- Multi-tab dengan pratinjau, tab private, dan Tutup semua. Tab biasa dipulihkan saat aplikasi dibuka lagi. Tab private tidak disimpan.
- Grup tab: tekan lama kartu tab untuk memindahkannya ke grup. Chip di atas daftar menyaring per grup, dan grup ikut dipulihkan.
- Geser bilah alamat ke kiri atau kanan untuk pindah tab.

### Privasi dan keamanan

- Pemblokir iklan dan pelacak. Daftar bawaan ada di `assets/adblock.txt`, dan Pengaturan > Engine > Filter iklan menambahkan EasyList dan EasyList Indonesia. Yang dipahami: `||host^`, `||host/jalur`, pengecualian `@@`, opsi `third-party`, dan penyembunyi elemen `##`. Aturan lain dilewati. Laporan Privasi menghitung yang diblokir.
- Izin per situs lewat menu Aa: JavaScript, pop-up, pindah situs, aplikasi lain, lokasi, kamera, mikrofon, dan unduhan. Hapus data bisa per jenis (cache, cookie, riwayat, atau semua).
- DNS over HTTPS lewat proxy lokal di dalam aplikasi. Jangan lacak dan blokir WebRTC lewat skrip.
- HTTP diizinkan secara bawaan agar situs lama bisa dibuka. Gembok hanya muncul untuk HTTPS, dan pilihan ini bisa dimatikan di Pengaturan > Engine.
- Akun tersimpan dienkripsi dengan Keystore, bisa diekspor dan diimpor dengan frasa sandi, dan diisikan ke formulir login lewat menu Aa. Kunci layar perangkat diminta sebelum akun dipakai atau dibuka.

### Unduhan

- Multipart (default 8 bagian, maksimal 25) dan 1 sampai 5 file bersamaan (default 3). Bisa dijeda dan dilanjutkan, unduh banyak sekaligus, ada notifikasi, dan lokasi simpan bisa diganti. Android 10 ke atas menyimpan ke folder Download, versi di bawahnya ke folder aplikasi.
- Sumber media di menu Aa mendaftar video, audio, dan playlist HLS yang diminta halaman.
- Unduhan HLS (`.m3u8`) memilih varian terbaik, menyambung segmen jadi `.ts` atau `.mp4`, dan bisa dijeda per segmen. AES-128 didukung, SAMPLE-AES belum.
- Perbarui tautan membuka halaman sumber. Unduhan berikutnya dalam 10 menit menggantikan tautan lama lalu melanjutkan. Tiap unduhan juga menampilkan apakah bisa dilanjutkan.
- Pemutar video luar bisa dipilih dari menu Aa.

### Halaman, riwayat, dan data

- Layar Halaman berisi Bookmark, Halaman tersimpan, dan Riwayat. Bookmark digabung dengan favorit, bisa diedit, digeser, dan diberi ikon teks, emoji, atau gambar. Delapan yang pertama tampil di halaman awal.
- Halaman tersimpan dibuka offline (MHTML). Riwayat lokal disimpan 90 hari dengan pencarian, dan tab private tidak dicatat.

### Userscript

- Skrip JavaScript sendiri per pola situs, dikelola di Pengaturan > Lainnya, dan bisa dihapus langsung dari daftar.
- Mengetuk tautan `.user.js` (Greasy Fork dan sejenisnya) membuka dialog pasang.
- Tersedia GM_addStyle, GM_getValue, GM_setValue, GM_deleteValue, GM_log, GM_info, dan GM_openInTab. GM_xmlhttpRequest tidak didukung karena CORS.
- Ekstensi Chrome tidak bisa dipakai karena Android WebView tidak punya sistem ekstensi.

### Tampilan dan pengaturan

- Pengaturan memakai bilah bawah liquid glass (library `backdrop`) dengan empat tab: Umum, Tampilan, Engine, dan Lainnya. Kolom pencarian menyaring judul.
- Tab Umum punya pintasan 2×2 dan bagian yang tertutup. Tab Tampilan punya pratinjau Beranda dan Jelajah yang memakai bilah asli aplikasi, jadi sama dengan yang sedang aktif. Tab Engine berisi mesin pencari, user agent, pemutar luar, dan filter iklan. Tab Lainnya berisi browser utama, userscript, dan Tentang.
- Tema, bahasa, orientasi, skala teks, dan latar beranda (gradasi, polos, atau foto) bisa dipilih.
- Ikon aplikasi berupa PNG biasa, jadi launcher yang menentukan bentuk dan latarnya.
- Mode dev tersembunyi: ketuk nomor versi 7 kali di Tentang untuk membuka Log.

## Catatan

- Font Inter (OFL) dan ikon Lucide (ISC). Lisensinya ada di folder `licenses`.
