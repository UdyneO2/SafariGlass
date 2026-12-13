# Build Pertama dan Verifikasi Implementation Plan

> **For agentic workers:** Implement this plan task-by-task, using one fresh subagent per task with a review between tasks (recommended), or implement the tasks yourself in order. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** APK `com.udyne.browser` terbangun di GitHub Actions, jalan di emulator API 30 dan 34, lalu lolos pemeriksaan di HP.

**Architecture:** Kode aplikasi sudah ada tetapi belum pernah dikompilasi dengan Android SDK. Rencana ini memakai GitHub Actions sebagai compiler dan emulator, serta memindahkan dua keputusan berisiko (ruang bar di ujung halaman dan mode kaca) ke fungsi murni yang bisa diuji.

**Tech Stack:** Kotlin 2.2.20, AGP 8.13.0, Gradle 8.13, Compose BOM 2025.10.00, JUnit 4.13.2, `reactivecircus/android-emulator-runner@v2`.

**Spec:** `plan.md` (akar proyek)

## Global Constraints

- minSdk 26, compileSdk dan targetSdk 36, JDK 17.
- Package `com.udyne.browser`, base width 393.
- Komposable maksimal 50 baris.
- Tidak menambah dependency aplikasi.
- Teks UI berbahasa Indonesia; komentar kode dan dokumen dalam kalimat biasa.
- Di luar cakupan: tahap 4 (bookmarks, reading list, history) dan tahap 6 (Chrome). Keduanya dibuat rencana terpisah setelah rencana ini selesai.

## Review Focus

1. Halaman yang hanya sedikit lebih panjang dari layar: baris terbawah tetap bisa dicapai dan tidak tertutup bar (Task 7).
2. Efek kaca di atas `WebView`: halaman tidak berkedip dan scroll tidak tersendat (Task 6 dan 7).
3. Android 8 sampai 11: aplikasi tidak crash dan bar berwarna solid (Task 4 dan 6).
4. Server DNS kustom mati atau salah: halaman gagal dengan pesan error, tidak menggantung (Task 5).
5. Keluar dari video layar penuh (tombol kembali, ganti tab, rotasi): orientasi dan bar sistem pulih, halaman tidak dimuat ulang (Task 7).

---

### Task 1: Repo dan CI

**Files:**
- Modify: `.github/workflows/build.yml`

**Interfaces:**
- Produces: repo GitHub dengan job `build` yang menjalankan `bash gradlew testDebugUnitTest assembleDebug --stacktrace`.

- [ ] **Step 1: Hubungkan GitHub (dikerjakan pemilik proyek)**

Hubungkan akun GitHub di pengaturan claude.ai, buat repo kosong, lalu sebutkan namanya. Tanpa langkah ini, unggah isi `peramban/` (termasuk `.github`) secara manual dan kirim log Actions ke chat.

- [ ] **Step 2: Simpan laporan walau build gagal**

Tambahkan step `actions/upload-artifact@v4` dengan `if: always()`, `name: reports`, `path: app/build/reports`.

- [ ] **Step 3: Commit awal dan push**

```bash
git init -b main
git add .
git commit -m "feat: peramban 0.1.0"
git remote add origin <url-repo>
git push -u origin main
```

Expected: run "Build APK" muncul di tab Actions.

---

### Task 2: Build hijau

**Files:**
- Modify: file yang disebut log compiler di `app/src/main/`

**Interfaces:**
- Consumes: job `build` dari Task 1.
- Produces: artifact `peramban-debug`.

- [ ] **Step 1: Baca error pertama di log `build`**

Area yang paling rawan karena belum pernah dikompilasi: `ui/components/LiquidGlass.kt`, `browser/BottomBar.kt` (SharedTransitionLayout), `dns/DnsSwitcher.kt` (ProxyController), `tabs/PrivateProfile.kt` (profil WebView).

- [ ] **Step 2: Perbaiki per kelompok error, commit, push**

Satu commit per penyebab, pesan `fix: <penyebab>`. Jangan menaikkan versi dependency kecuali error memang menunjuk versinya. Ulangi Step 1 sampai hijau.

- [ ] **Step 3: Verifikasi**

Expected: `BUILD SUCCESSFUL`, semua unit test lulus, artifact `peramban-debug` berisi satu APK.

---

### Task 3: (selesai di luar rencana)

Ruang bar di ujung halaman sudah diganti: ukuran `WebView` tidak berubah saat scroll, bar mengecil di dasar halaman, dan halaman pendek diberi ruang setelah selesai dimuat. Kaca tidak lagi merekam `WebView`. Yang tersisa adalah memeriksanya di Task 6 dan 7: halaman tidak berkedip dan baris terakhir halaman pendek tidak tertutup.

---

### Task 4: Mode kaca per versi Android

**Files:**
- Create: `app/src/main/java/com/udyne/browser/ui/components/GlassMode.kt`
- Modify: `ui/components/LiquidGlass.kt`
- Test: `app/src/test/java/com/udyne/browser/ui/GlassModeTest.kt`

**Interfaces:**
- Produces: `enum class GlassMode { SOLID, BLUR, LENS }` dan `fun glassMode(sdk: Int): GlassMode`

- [ ] **Step 1: Tulis test yang gagal**

```kotlin
class GlassModeTest {
    @Test fun modeFollowsAndroidVersion() {
        val expected = mapOf(
            26 to GlassMode.SOLID, 30 to GlassMode.SOLID,
            31 to GlassMode.BLUR, 32 to GlassMode.BLUR,
            33 to GlassMode.LENS,
        )
        expected.forEach { (sdk, mode) -> assertEquals(mode, glassMode(sdk)) }
    }
}
```

- [ ] **Step 2: Jalankan**

Run: `bash gradlew testDebugUnitTest --tests '*GlassModeTest'`
Expected: FAIL, `Unresolved reference: glassMode`

- [ ] **Step 3: Implementasikan `glassMode` dan pakai di `liquidGlass`**

Pemeriksaan `Build.VERSION.SDK_INT` di `@RequiresApi` tetap ada agar lint tidak gagal.

- [ ] **Step 4: Jalankan lagi**

Expected: PASS.

- [ ] **Step 5: Commit** `refactor: isolate glass mode selection`

---

### Task 5: Kegagalan DNS tidak menggantung

**Files:**
- Test: `app/src/test/java/com/udyne/browser/dns/DnsTest.kt`

**Interfaces:**
- Consumes: `LocalDnsProxy(resolve: (String) -> List<InetAddress>)`, `start()`, `port: Int`

- [ ] **Step 1: Tambahkan test**

```kotlin
@Test(timeout = 5_000)
fun failedLookupReturnsBadGateway() {
    LocalDnsProxy { throw UnknownHostException(it) }.use { proxy ->
        proxy.start()
        Socket("127.0.0.1", proxy.port).use { client ->
            val request = "CONNECT contoh.test:443 HTTP/1.1\r\n\r\n"
            client.getOutputStream().write(request.toByteArray())
            val status = client.getInputStream().bufferedReader().readLine()
            assertEquals("HTTP/1.1 502 Bad Gateway", status)
        }
    }
}
```

- [ ] **Step 2: Jalankan**

Run: `bash gradlew testDebugUnitTest --tests '*DnsTest'`
Expected: 4 test lulus. Test ini mengunci perilaku yang sudah ada, jadi langsung hijau. Jika gagal, perbaiki `LocalDnsProxy.serve`.

- [ ] **Step 3: Commit** `test: pin proxy behaviour on DNS failure`

---

### Task 6: Smoke test di emulator

**Files:**
- Create: `ci/smoke.sh`
- Modify: `.github/workflows/build.yml`

**Interfaces:**
- Consumes: build hijau dari Task 2.
- Produces: artifact `screenshots-api<level>` berisi `start.png`, `page.png`, `scrolled.png`, `logcat.txt`.

- [ ] **Step 1: Tulis `ci/smoke.sh`**

Urutannya:
1. `bash gradlew installDebug`, `adb logcat -c`.
2. `adb shell am start -W -n com.udyne.browser/.MainActivity`, tunggu 5 detik, simpan `start.png` dengan `adb exec-out screencap -p`.
3. `adb shell uiautomator dump /sdcard/ui.xml`, ambil `bounds` node `text="Wikipedia"`, ketuk titik tengahnya, tunggu 10 detik, simpan `page.png`.
4. `adb shell input swipe` dari bawah ke atas, simpan `scrolled.png`.
5. Simpan `adb logcat -d` ke `logcat.txt`. Keluar dengan kode 1 jika ada `FATAL EXCEPTION`, atau `adb shell pidof com.udyne.browser` kosong, atau node `Wikipedia` tidak ditemukan.

- [ ] **Step 2: Tambahkan job `smoke`**

`needs: build`, matrix `api-level: [30, 34]`, `arch: x86_64`, `script: bash ci/smoke.sh`, upload artifact dengan `if: always()`. Sebelum emulator, aktifkan KVM:

```bash
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
sudo udevadm control --reload-rules
sudo udevadm trigger --name-match=kvm
```

- [ ] **Step 3: Push dan periksa screenshot**

Expected: kedua job hijau. `page.png` menampilkan halaman, bukan bidang kosong. `start.png` di API 34 menunjukkan bar kaca buram dan di API 30 bar solid. `scrolled.png` menampilkan pill.

- [ ] **Step 4: Commit** `ci: add emulator smoke test`

---

### Task 7: Pemeriksaan di HP

**Files:**
- Create: `docs/device-checklist.md`
- Modify: `README.md` (bagian Status)

**Interfaces:**
- Consumes: APK `peramban-debug`.

- [ ] **Step 1: Tulis checklist, satu baris per pemeriksaan dengan hasil yang diharapkan**

| Pemeriksaan | Diharapkan |
|---|---|
| Buka halaman panjang, scroll cepat | Halaman tidak berkedip atau tersendat |
| Scroll sampai dasar halaman | Baris terakhir terlihat di atas bar |
| Video YouTube, tombol layar penuh | Lanskap, bar sistem hilang, video terus jalan |
| Tombol kembali saat layar penuh | Kembali ke halaman yang sama tanpa muat ulang |
| Putar HP saat dan setelah layar penuh | Tidak crash, orientasi pulih setelah keluar |
| Tab private, buka situs, tutup tab | Situs tidak muncul di tab biasa |
| DNS kustom `https://salah.invalid/dns-query` | Halaman error muncul, tidak memuat terus |
| Mode gelap | Teks bar terbaca di atas halaman terang dan gelap |

- [ ] **Step 2: Pemilik proyek menjalankan checklist**

Kirim hasil dan screenshot. Bandingkan bentuk bar dengan frame toolbar dari kit Liquid Glass.

- [ ] **Step 3: Perbaiki temuan**

Satu commit per temuan. Jika kaca bermasalah di HP tertentu, buat `glassMode` mengembalikan `SOLID` untuk kondisi itu dan tambahkan kasusnya ke `GlassModeTest`.

- [ ] **Step 4: Perbarui Status di `README.md`**

Ganti kalimat "Belum pernah dikompilasi..." dengan hasil build, emulator, dan HP yang sebenarnya.

- [ ] **Step 5: Commit** `docs: record device verification`
