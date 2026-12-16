# Pengaturan Empat Tab Implementation Plan

> **For agentic workers:** Implement this plan task-by-task, using one fresh subagent per task with a review between tasks (recommended), or implement the tasks yourself in order. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Menyusun ulang pengaturan menjadi Umum, Tampilan, Lanjutan, Tentang, memindahkan daftar ke layar sendiri, dan menambah tema, bahasa, orientasi, serta saklar HTTP.

**Architecture:** Logika keputusan ditulis sebagai fungsi Kotlin murni agar bisa diuji tanpa Android. Pilihan tampilan disimpan di SharedPreferences karena bahasa harus terbaca sebelum layar pertama dibuat. `LiquidBottomTabs` dipakai tanpa perubahan.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-14-pengaturan-empat-tab-design.md`

Semua path di bawah relatif terhadap `app/src/main/java/com/udyne/browser/` kecuali ditulis lain.

## Global Constraints

- Composable maksimal 50 baris. Ukuran memakai `Int.fdp`. minSdk 26.
- Tanpa dependensi baru.
- Tema: Sistem, Terang, Gelap. Mode private selalu gelap.
- Bahasa: Sistem, Indonesia, English. `values/` tetap Indonesia dan menjadi cadangan.
- Orientasi: Otomatis, Potret, Lanskap.
- HTTP default mati. Jumlah pecahan 1–25. File bersamaan 1–5, default 3.
- Proyek belum berupa repositori git, jadi tidak ada langkah commit.
- Tes dijalankan dengan `./gradlew testDebugUnitTest` di CI, atau dengan `kotlinc` dan stub JUnit di sesi tanpa Android SDK. Kode Compose tidak bisa dikompilasi di sesi itu.

## Review Focus

- Pengalihan server dari `https` ke `HTTP://` saat HTTP mati: harus diblokir dengan pesan (Task 2).
- Kunci teks yang lupa diterjemahkan atau beda argumen format: tes harus gagal (Task 6).
- Nilai simpanan rusak atau tidak dikenal: kembali ke default, tidak mogok (Task 1).
- Tema Terang dengan tab private: tetap gelap (Task 1).
- Batas unduhan diturunkan saat 5 sedang berjalan: yang berjalan diteruskan, antrean menunggu (Task 3).

---

### Task 1: Tema dan orientasi

**Files:** Create `data/Appearance.kt`, `data/AppearanceStore.kt`; Modify `MainActivity.kt`, `browser/BrowserScreen.kt` (`AppTheme`); Test `app/src/test/java/com/udyne/browser/data/AppearanceTest.kt`

**Interfaces:**
- Produces: `enum ThemeMode { SYSTEM, LIGHT, DARK }`, `enum Language { SYSTEM, ID, EN }`, `enum Orientation { AUTO, PORTRAIT, LANDSCAPE }`, `data class Appearance(theme, language, orientation)`, `inline fun <reified T : Enum<T>> parseChoice(name: String?, default: T): T`, `fun isDark(theme: ThemeMode, systemDark: Boolean, isPrivate: Boolean): Boolean`
- Produces: `AppearanceStore.of(context)` dengan `value: StateFlow<Appearance>` dan `update(change: (Appearance) -> Appearance)`; file preferensi `appearance`

- [ ] Tulis tes: `unknownChoiceFallsBack` (`parseChoice("BIRU", ThemeMode.SYSTEM) == ThemeMode.SYSTEM`, sama untuk `null`); `privateIsAlwaysDark` (`isDark(LIGHT, false, true)`); `themeOverridesSystem` (`!isDark(LIGHT, true, false)`, `isDark(DARK, false, false)`)
- [ ] Jalankan, pastikan gagal kompilasi
- [ ] Tulis `Appearance.kt` dan `AppearanceStore.kt`
- [ ] `AppTheme` memakai `isDark(...)`; `MainActivity` mengamati store dan mengisi `requestedOrientation` (`UNSPECIFIED`, `PORTRAIT`, `LANDSCAPE`)
- [ ] Jalankan tes, pastikan lolos

### Task 2: Saklar HTTP

**Files:** Create `browser/HttpPolicy.kt`; Modify `data/SettingsRepository.kt`, `browser/BrowserViewModel.kt`, `tabs/Tab.kt`, `browser/PageClient.kt`, `browser/WebController.kt`, `res/values/strings.xml`; Test `app/src/test/java/com/udyne/browser/browser/HttpPolicyTest.kt`

**Interfaces:**
- Produces: `fun blocksHttp(url: String, allowHttp: Boolean): Boolean`; `SettingsRepository.allowHttp: Flow<Boolean>` dan `setAllowHttp(Boolean)`; `BrowserViewModel.allowHttp: StateFlow<Boolean>`; `BrowserEvents.isHttpAllowed(): Boolean`
- Teks `http_blocked`: "Halaman ini memakai HTTP yang tidak aman. Izinkan di Pengaturan > Lanjutan."

- [ ] Tulis tes: `plainHttpIsBlocked` (`blocksHttp("http://a.com", false)`), `upperCaseSchemeIsBlocked` (`"HTTP://a.com"`), `httpsPasses`, `allowedHttpPasses`, `lookalikeIsNotHttp` (`"https://http.example"` lolos)
- [ ] Jalankan, pastikan gagal
- [ ] Tulis `blocksHttp`
- [ ] Terapkan di tiga pintu: `WebController.load` (juga dipakai tab baru dan sesi yang dipulihkan), `shouldOverrideUrlLoading` (termasuk pengalihan server), dan `shouldInterceptRequest` untuk main frame. Ketiganya memanggil `events.onError(url, getString(R.string.http_blocked))`; yang terakhir dikirim ke thread utama.
- [ ] Jalankan tes, pastikan lolos

### Task 3: Daftar iklan dan batas file bersamaan

**Files:** Modify `browser/TrackerBlocker.kt`, `download/Downloads.kt`, `download/DownloadPlan.kt`; Test `TrackerBlockerTest.kt`, `download/DownloadTest.kt`

**Interfaces:**
- Produces: `const val DEFAULT_ACTIVE = 3`, `const val MAX_ACTIVE_LIMIT = 5`, `fun clampActive(value: Int): Int`; `Downloads.maxActive: StateFlow<Int>` dan `setMaxActive(Int)` (menggantikan konstanta `MAX_ACTIVE`, disimpan di preferensi `downloads` kunci `active`)

- [ ] Tulis tes: `adNetworksAreBlocked` (`ads.pubmatic.com`, `x.popads.net`, `applovin.com`); `activeLimitIsClamped` (`clampActive(0) == 1`, `clampActive(9) == 5`)
- [ ] Jalankan, pastikan gagal
- [ ] Tambah domain: `adsafeprotected.com`, `pubmatic.com`, `rubiconproject.com`, `openx.net`, `moatads.com`, `casalemedia.com`, `smartadserver.com`, `popads.net`, `propellerads.com`, `adsterra.com`, `mgid.com`, `applovin.com`
- [ ] Tambah `clampActive` dan `setMaxActive`; `setMaxActive` memanggil `pump()` dan tidak menghentikan unduhan yang berjalan
- [ ] Jalankan tes, pastikan lolos

### Task 4: Layar Bookmark, Riwayat, Unduhan, dan menu Aa

**Files:** Create `settings/ListScreens.kt`; Modify `browser/BrowserScreen.kt`, `browser/TabScreen.kt`, `browser/BottomBar.kt`, `browser/PageMenu.kt`, `browser/SettingsRoute.kt`, `settings/BookmarkList.kt`, `settings/HistoryList.kt`, `settings/DownloadsTab.kt` (ganti nama menjadi `DownloadList.kt`)

**Interfaces:**
- Produces: `enum Overlay { NONE, SETTINGS, BOOKMARKS, HISTORY, DOWNLOADS }`; `ListScreen(title: String, onClose: () -> Unit, content: @Composable () -> Unit)`; `BrowserActions.openDownloads: () -> Unit`
- `BookmarkList`, `HistoryList`, `DownloadList` menerima `bottomSpace: Dp` sebagai ganti `tabBarSpace()`

- [ ] `TabScreen.onSettings: (Int) -> Unit` menjadi `onOpen: (Overlay) -> Unit`; tombol buku dan "Lihat semua" membuka `BOOKMARKS`
- [ ] `ListScreen`: latar dan `SheetHeader` sama seperti `SettingsScreen`, tanpa kapsul tab. Tutup dari `HISTORY` kembali ke `SETTINGS`.
- [ ] `DownloadList`: hapus `PartsSetting` dari daftar; urutkan yang belum `DONE` di atas, lalu terbaru
- [ ] Menu Aa: baris `R.string.downloads` di atas "Unduh banyak", tampil juga di halaman kosong
- [ ] Periksa: `kotlinc` atas semua sumber tidak menghasilkan error sintaks, dan `grep -rn "showBookmarks\|onSettings"` tidak menyisakan rute lama

### Task 5: Empat tab

**Files:** Create `ui/components/CollapsibleSection.kt`, `settings/GeneralTab.kt`, `settings/DisplayTab.kt`, `settings/AdvancedTab.kt`; Modify `settings/SettingsScreen.kt`, `settings/SiteTab.kt`, `settings/AboutTab.kt`, `browser/SettingsRoute.kt`, `res/values/strings.xml`, `README.md`; Delete `settings/ExploreTab.kt`

**Interfaces:**
- Produces: `CollapsibleSection(title: String, expanded: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit)`; `const val TAB_GENERAL = 0`, `TAB_DISPLAY = 1`, `TAB_ADVANCED = 2`, `TAB_ABOUT = 3`
- Consumes: `AppearanceStore` (Task 1), `allowHttp` (Task 2), `maxActive` (Task 3), `Overlay.HISTORY` (Task 4)

- [ ] `GeneralTab`: satu kolom gulir berisi Situs (izin saja), Data (baris "Riwayat" yang membuka `HISTORY`, lalu `BrowserOptions`), Unduhan (dua penghitung − / +), Lainnya (`DnsSettings`, saklar "Blokir iklan dan pelacak"). Tidak boleh ada `LazyColumn` di dalamnya. Semua bagian awalnya tertutup dan statusnya disimpan dengan `rememberSaveable`.
- [ ] `DisplayTab`: tiga `SegmentedControl` untuk tema, bahasa, orientasi
- [ ] `AdvancedTab`: `IosSwitch` "Izinkan HTTP" dengan satu kalimat risikonya
- [ ] Ikon tab: `ic_settings`, `ic_text_size`, `ic_shield`, `ic_info`
- [ ] Periksa: composable ≤ 50 baris, semua `R.string` ada, tidak ada teks tak terpakai

### Task 6: Dua bahasa

**Files:** Create `data/Localized.kt`, `app/src/main/res/values-en/strings.xml`; Modify `MainActivity.kt`, `download/DownloadService.kt`, `settings/AboutTab.kt`, `settings/DisplayTab.kt`; Test `app/src/test/java/com/udyne/browser/StringsTest.kt`

**Interfaces:**
- Produces: `fun Context.localized(language: Language): Context` (`SYSTEM` mengembalikan `this`; selain itu `createConfigurationContext` dengan locale `id` atau `en`)

- [ ] Tulis tes yang membaca kedua file (path relatif terhadap `app/`): `everyKeyIsTranslated` (himpunan `name` sama) dan `formatArgumentsMatch` (daftar `%…d` / `%…s` per kunci sama)
- [ ] Jalankan, pastikan gagal karena `values-en` belum ada
- [ ] Tulis `values-en/strings.xml` untuk semua kunci; `app_name` tetap "Peramban"
- [ ] Ganti teks Indonesia yang ditulis langsung di `AboutTab` ("AndroidX dan Jetpack Compose") dengan nama netral "AndroidX, Jetpack Compose"
- [ ] `attachBaseContext` di `MainActivity` dan `DownloadService` memakai `localized`; mengganti bahasa memanggil `recreate()`
- [ ] Jalankan semua tes, pastikan lolos, lalu buat ulang `peramban.zip`

## Cek di HP (setelah CI hijau)

- Ganti bahasa: menu, dialog, dan notifikasi unduhan ikut berubah, tab tetap ada.
- Putar layar dengan setiap pilihan orientasi.
- Buka `http://neverssl.com` dengan saklar mati lalu hidup.
