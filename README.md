# Aether Browser Android

Android WebView wrapper bundling `aether_browser.html` with automated GitHub Actions CI, R8 full-mode shrinking, and automatic release signing.

## Update Workflow
1. Preview and test updates in `aether_browser.html`.
2. Replace `app/src/main/assets/aether_browser.html` with the updated HTML file.
3. Push to `main` to build a signed R8 release APK and publish a GitHub Release.

## Keystore Behavior
- If `KEYSTORE_BASE64` is empty in **Settings -> Secrets and variables -> Actions**, CI generates a fresh PKCS12 keystore and uploads `release.keystore` inside the workflow artifact.
- Save that artifact's `release.keystore` as `KEYSTORE_BASE64` (`base64 -w 0 release.keystore`) so future APK updates keep the same signature.
