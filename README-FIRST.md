# ACS SSC27Official — Hybrid repository v1.2.0

This repository contains the shared HTML learning app, Android WebView shell, signed GitHub content updater, preview-only importer, PC launcher, and responsive ACS Material 3 Expressive design system. This is a hybrid WebView application, not a native Jetpack Compose rewrite.

## 1. Update your existing GitHub repository

1. Download and extract the v1.2.0 repository ZIP.
2. Back up your current repository. In GitHub Desktop create branch `m3-expressive-v1.2.0`.
3. Copy the **contents** of the extracted repository folder into the root of your existing repository; merge/replace matching paths. Do not nest the starter folder.
4. Confirm the root contains `android/`, `web/`, `scripts/`, `update/`, `.github/`, `design/`, `docs/`, `README-FIRST.md` and `START_PC_VERSION.bat`.
5. Add the permitted Android Bengali font file as `android/app/src/main/assets/fonts/acs_bengali.ttf`. The font binary is intentionally omitted from the ZIP. Read `android/BENGALI_FONT_RIGHTS_NOTICE.md` before publishing.
6. Commit and push the branch. Review the pull request and merge only after the preview build passes.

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
5. Launch the Preview APK online. It opens the last working local HTML immediately, checks beta in the background, verifies/stages the update and tells you when it is ready. Restart the Preview app to activate it. The importer is also available in Preview only: tap the small footer app-information line seven times and choose a local content ZIP.
6. Test. Once accepted, run the publisher for `stable` with a version higher than the current stable version. The public stable APK checks `update/stable.json` on launch.

The updater fetches HTML/CSS/JS/data/assets only. Native Java, permissions, Android notification/shortcut capability or system-level changes still require a new APK. It uses signed manifests, SHA-256 verification, safe path extraction, app-private staging, next-launch activation and rollback if the new content fails its first load acknowledgement.

## 5. Create the permanent Android APK signing key before public release

The content-signing key is separate from the Android APK signing keystore. Create a permanent Android keystore on your own PC and protect it. Example PowerShell commands:

```powershell
keytool -genkeypair -v -keystore acs-ssc27-release.jks -alias acs-ssc27-release -keyalg RSA -keysize 4096 -validity 10000
$bytes = [IO.File]::ReadAllBytes('.\acs-ssc27-release.jks')
[Convert]::ToBase64String($bytes) | Set-Content -NoNewline -Encoding ascii '.\acs-release-keystore-b64.txt'
```

Add Actions secrets `ACS_ANDROID_KEYSTORE_B64`, `ACS_ANDROID_KEYSTORE_PASSWORD`, `ACS_ANDROID_KEY_ALIAS` and `ACS_ANDROID_KEY_PASSWORD`. Use the same keystore for every future stable APK. Never commit its binary or passwords. If an older debug APK has a different signing certificate, uninstall that old test copy before installing the first production-signed APK.

Then run Actions → **Build and publish ACS SSC27Official Stable APK** on `main`. Do not publish until the preview APK has been tested.

## 6. PC version

Install Python 3 on Windows and run `START_PC_VERSION.bat`. It downloads and verifies Google Sans Flex, starts a local HTTP server and opens the shared `web/index.html`. PC uses the system Bengali font fallback; the supplied Bengali TTF is Android-only according to its metadata and is not packaged for PC.

## Implemented in v1.2.0

- Shared hybrid app and responsive M3 Expressive design across home, course, subject, chapter, search, saved, history, player and settings screens.
- ACS semantic light/dark color roles, amber primary/coral secondary/blue tertiary, tonal surface hierarchy, responsive shapes, reduced-motion-aware CSS interactions, high contrast, and optional Android wallpaper-derived roles.
- Desktop navigation drawer, tablet rail and mobile five-destination navigation.
- Cross-course search, saved/bookmarked classes, watch history, local completion, continue-learning state, class share, theme preferences and local-data controls.
- Existing FRB and Academic course records (356 total) and YouTube/Bunny/slide handling preserved.
- Google Sans Flex for English; optional Android-only Bengali TTF scoped to Bengali Unicode. No personal-name credit appears in the app UI.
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
