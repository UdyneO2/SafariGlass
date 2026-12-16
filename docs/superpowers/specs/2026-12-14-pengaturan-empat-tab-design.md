# Desain: Pengaturan empat tab, menu Aa, dan dua bahasa

Disetujui 2026-12-14.

## Tujuan

Pengaturan lebih mudah dicari: setiap fitur punya satu tempat yang jelas. Bagian dari MVP seluruh aplikasi.

## Susunan

Kapsul tab Liquid Glass tetap dipakai, dengan empat tab:

| Tab | Isi |
| --- | --- |
| Umum | Empat bagian yang bisa dilipat: Situs (izin), Data (hapus data, riwayat), Unduhan (jumlah pecahan 1–25, maksimal file bersamaan 1–5 dengan default 3), Lainnya (DNS, pemblokir iklan dan pelacak) |
| Tampilan | Tema (Sistem, Terang, Gelap), bahasa (Sistem, Indonesia, English), orientasi layar (Otomatis, Potret, Lanskap) |
| Lanjutan | Izinkan HTTP |
| Tentang | Versi dan lisensi |

## Di luar Pengaturan

- Tombol buku di toolbar membuka halaman Bookmark tersendiri.
- Menu Aa mendapat "Unduhan": daftar unduhan dengan progres, jeda, lanjut, batal, dan buka. "Tambah ke bookmark" sudah ada dan tetap.

## Perilaku

- Mode private selalu gelap, apa pun tema yang dipilih.
- HTTP default mati. Halaman HTTP yang diblokir menampilkan pesan yang menjelaskan cara mengizinkannya.
- Pemblokir iklan memperluas pemblokir pelacak dengan daftar domain iklan. Iklan yang menyatu dengan halaman tetap tampil.
- Daftar unduhan menampilkan yang berlangsung di atas, yang selesai di bawahnya, agar file yang sudah diunduh tetap bisa dibuka.

## Pendekatan

1. Susun ulang layar yang ada dengan komponen lipat baru. Perubahan kecil, memakai ulang `SiteTab`, `HistoryList`, `DownloadsTab`, dan `BrowserOptions`. **Dipilih.**
2. Menulis ulang pengaturan dengan navigasi bertingkat (layar per bagian). Lebih rapi untuk menu panjang, tetapi tidak sesuai dengan permintaan menu yang dilipat.

## Di luar lingkup

Upload file, browser default, menu tekan lama, pemulihan saat WebView mogok, cari di halaman, tampilan Chrome.

## Diserahkan ke pembuat

Tata letak di dalam tiap bagian lipat, cara menyimpan pilihan, dan cara menerapkan bahasa di Android 12 ke bawah.
