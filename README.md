# RexInsta

Modular Instagram enhancement suite for Android (`com.instagram.android` 458.0.0+), built in Kotlin with **LSPosed (Root)** and **LSPatch (Non-Root)** support.

## Highlights
- **Root + Non-Root:** One APK works in LSPosed Manager (root) and embedded via LSPatch (non-root) using `RexPrefsProvider`.
- **Obfuscation-resilient:** Uses **DexKit** to resolve obfuscated `X.xxx` classes/methods once per Instagram `versionCode` and caches them locally.
- **MobileConfig Feature Lab:** Hooks Instagram's `MobileConfigManagerHolderImpl.getOrCreateOverridesTableHolder()` directly and parses `assets/params_map.txt`.
- **Encrypted Backups:** Export/import settings as plain JSON or password-protected AES-256-GCM.

## Build
- **GitHub Actions:** Push to `main` or trigger the `Build RexInsta APK` workflow to download `RexInsta-debug-apk`.
- **Android Studio:** Open this folder and run **Build → Build APK(s)**.
