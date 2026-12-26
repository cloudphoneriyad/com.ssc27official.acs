# ACS SSC27Official — Hybrid repository v1.2.0

This repository contains the shared HTML learning app, Android WebView shell, signed GitHub content updater, preview-only importer, PC launcher, and responsive ACS Material 3 Expressive design system. This is a hybrid WebView application, not a native Jetpack Compose rewrite.

## 1. Update your existing GitHub repository

1. Download and extract the v1.2.0 repository ZIP on your PC.
2. On GitHub.com, open `cloudphoneriyad/com.ssc27official.acs` and download a backup of the current repository before replacing anything.
3. Use **Add file → Upload files** and upload the contents of the extracted `repository/` folder to the repository root. Do not upload the outer `repository` folder as a nested directory. Make sure `.github/workflows/` is included; Windows may hide `.github` unless hidden items are enabled in File Explorer.
4. Confirm the repository root contains `android/`, `web/`, `scripts/`, `update/`, `.github/`, `design/`, `docs/`, `README.md`, `README-FIRST.md` and `START_PC_VERSION.bat`.
5. Remove the legacy `ACS_SSC27Official_Android_Project.zip` and the old archive-based `.github/workflows/build-apk.yml` workflow after confirming the new `android/` and `.github/workflows/android-*.yml` files are present. Keep `android-build.yml`, `android-release.yml` and `publish-content.yml`.
6. The custom Bengali TTF is intentionally not included because its public redistribution rights have not been verified. The first Stable APK uses Android's Bengali system-font fallback. Do not add the Library TTF to a public repository or APK unless you have permission to redistribute it.
7. Commit the upload to `main`, then run **Build ACS SSC27Official Android Preview** from Actions before attempting Stable.

## 2. Configure GitHub Actions

Open repository Settings → Actions → General and enable **Read and write permissions** for workflows. Add repository secret `CONTENT_SIGNING_PRIVATE_KEY_B64` from the separately supplied private key file. Never commit that secret. Back it up securely; the APK contains only its matching public key.

## 3. Build the Preview APK

1. Open Actions → **Build ACS SSC27Official Android Preview** → Run workflow on `main`.
2. Download `ACS-SSC27Official-preview-v1.2.0`.
3. Install it; its application ID is `com.ssc27official.acs.preview`, separate from the stable app. Debug preview builds use the beta content channel.
4. Test the design and learning flows on WSA and, especially, a physical Android phone. Test status/navigation insets, player fullscreen, slides, fonts, light/dark, wallpaper colors, offline opening and reduced motion.

The workflow uses JDK 17, Gradle 9.6.0, Android API 37.0 and Build Tools 36.0.0. It runs the repository validator before compiling. The project does not contain a Gradle Wrapper JAR, so GitHub Actions installs Gradle directly.

## 4. Publish updated HTML content

1. Edit `web/index.html`, `web/css/`, and related content assets. Keep app and content versions separate.
2. Push changes to `main`.
3. Actions → **Publish ACS HTML content (Beta or Stable)** → Run workflow.
4. Enter a higher semantic content version, choose `beta`, and add release notes. The workflow downloads Google Sans Flex v6.000, verifies the pinned archive hash, builds a ZIP, computes SHA-256, signs the manifest, creates a GitHub Release asset and commits `update/beta.json`.
5. Launch the Preview APK online. It opens the last working local HTML immediately, checks beta in the background, verifies/stages the update and tells you when it is ready. Restart the Preview app to activate it. The Preview Settings page now includes a visible **Import HTML package (.zip)** control; it accepts a structured content ZIP, not a standalone HTML file. The seven-tap footer gesture remains as a fallback.
6. Test. Once accepted, run the publisher for `stable` with a version higher than the current stable version. The public stable APK checks `update/stable.json` on launch.

The updater fetches HTML/CSS/JS/data/assets only. Native Java, permissions, Android notification/shortcut capability or system-level changes still require a new APK. It uses signed manifests, SHA-256 verification, safe path extraction, app-private staging, next-launch activation and rollback if the new content fails its first load acknowledgement.

## 5. Create the permanent Android APK signing key before public release

The content-signing key is separate from the Android APK signing keystore. Create a permanent Android keystore on your own PC and protect it. The source package does not contain an APK keystore. Example PowerShell commands:

```powershell
keytool -genkeypair -v -keystore acs-ssc27-release.jks -alias acs-ssc27-release -keyalg RSA -keysize 4096 -validity 10000
$bytes = [IO.File]::ReadAllBytes('.\acs-ssc27-release.jks')
[Convert]::ToBase64String($bytes) | Set-Content -NoNewline -Encoding ascii '.\acs-release-keystore-b64.txt'
```

Add Actions secrets `ACS_ANDROID_KEYSTORE_B64`, `ACS_ANDROID_KEYSTORE_PASSWORD`, `ACS_ANDROID_KEY_ALIAS` and `ACS_ANDROID_KEY_PASSWORD`. Use the same keystore for every future stable APK. Never commit its binary or passwords. If an older debug APK has a different signing certificate, uninstall that old test copy before installing the first production-signed APK.

Then run Actions → **Build and publish ACS SSC27Official Stable APK** on `main`. The workflow verifies the signature and uploads the APK plus SHA-256 file. Do not publish until the Preview APK has been tested and the signing identity is permanently backed up. If the previous v1.0.2 APK was signed with another key, Android cannot install this as an in-place update; users may need to uninstall the old test build first.

## 6. PC version

Install Python 3 on Windows and run `START_PC_VERSION.bat`. It downloads and verifies Google Sans Flex, starts a local HTTP server and opens the shared `web/index.html`. PC uses the system Bengali font fallback; the supplied Bengali TTF is Android-only according to its metadata and is not packaged for PC.

## Implemented in v1.2.0

- Shared hybrid app and responsive M3 Expressive design across home, course, subject, chapter, search, saved, history, player and settings screens.
- ACS semantic light/dark color roles, amber primary/coral secondary/blue tertiary, tonal surface hierarchy, responsive shapes, reduced-motion-aware CSS interactions, high contrast, and optional Android wallpaper-derived roles.
- Desktop navigation drawer, tablet rail and mobile five-destination navigation.
- Cross-course search, saved/bookmarked classes, watch history, local completion, continue-learning state, class share, theme preferences and local-data controls.
- Existing FRB and Academic course records (356 total) and YouTube/Bunny/slide handling preserved.
- Google Sans Flex for English; Android Bengali system-font fallback until a redistributable custom Bengali font is approved. No personal-name credit appears in the app UI.
- Tablet course navigation now highlights only the selected FRB or Academic destination; the left indicator is inset from the tile edge.
- Preview Settings exposes a visible structured HTML ZIP import control; Stable does not expose import.
- GitHub beta/stable signed content updater and Preview-only import workflow.

## Honest implementation boundaries

This is an M3 Expressive **web-layer implementation** inside a hybrid WebView app. It uses Material semantic role names, curated ACS tonal role values and CSS motion/shape transitions. It is not a native Compose `MaterialExpressiveTheme`, and it does not claim to use Compose-only `MotionScheme` or shape-morph APIs in a browser. Android 12+ wallpaper roles can be injected by the native bridge; ACS brand scheme is fallback. Notifications, native launcher shortcuts and full app-link domain verification remain future native tasks. Physical-device and full browser visual testing is still required; a successful source validation is not proof of an APK build or device compatibility.

## Design references

- Material 3: https://m3.material.io/
- Material 3 for Compose: https://developer.android.com/develop/ui/compose/designsystems/material3
- Material Color Utilities / HCT: https://github.com/material-foundation/material-color-utilities
- Motion scheme: https://developer.android.com/reference/kotlin/androidx/compose/material3/MotionScheme
- Essentials: https://github.com/sameerasw/essentials
- Clash Nyanpasu: https://github.com/libnyanpasu/clash-nyanpasu
- Material 3 Figma community kit: https://www.figma.com/community/file/1035203688168086460/material-3-design-kit
