# ACS SSC27Official — Android project

This project is the Android shell for the ACS SSC27Official learning library. It uses a shared HTML/CSS/JavaScript experience inside Android WebView, with native Android services for navigation, system bars, content updates and the developer preview importer.

## Current app baseline

- App ID (stable): `com.ssc27official.acs`
- Preview app ID: `com.ssc27official.acs.preview`
- App version: `1.2.0` (versionCode `15`)
- Minimum Android: Android 7 / API 24
- Compile / target SDK: API 37.0
- Android Gradle Plugin: 9.5.0
- Gradle: 9.6.0
- JDK: 17
- WebView asset origin: `https://com.ssc27official.acs/`

## Architecture

- `MainActivity` hosts the shared web library, handles the system-bar insets and routes app-origin requests through AndroidX `WebViewAssetLoader`.
- `ContentUpdateManager` checks the stable or beta manifest, verifies its RSA signature, downloads a content ZIP, checks the package SHA-256, extracts only safe/allowed file paths into app-private storage, stages it and tries it on the next launch.
- A content trial is considered successful only after the HTML page calls `SSC27Android.contentLoaded()`. If the next launch does not confirm successful loading, the previous content version is restored.
- Stable release APKs use the `stable` channel. Debug APKs use the separate `.preview` application ID and the `beta` channel.
- The local HTML is stored under `../web/`; the Gradle build syncs it into `app/src/main/assets/www/`.

## Typography

- English/Latin: Google Sans Flex v6.000, downloaded from the official Google Fonts GitHub release. The Android archive SHA-256 is pinned in `app/build.gradle` and in `scripts/prepare_google_sans_flex.py`.
- Bengali on Android: uses the device's Bengali system-font fallback by default. An optional `acs_bengali.ttf` can be added only after confirming its licence permits app embedding and redistribution.
- PC: Google Sans Flex for English; Bengali uses the computer's installed Bengali system font because the supplied Bengali TTF metadata restricts it to Android/non-PC use.
- The Google Sans Flex OFL licence is fetched during the build and copied into the app/content package.

**Font rights warning:** the supplied Bengali TTF metadata identifies Indian Type Foundry copyright and contains a “Not for use in PC or any non-android OS” note. Its metadata is not a complete redistribution licence. Confirm that you have permission to embed and distribute it in an APK and public content ZIP before making a public release. The PC edition deliberately does not package this TTF.

## Android build (GitHub Actions)

The repository workflow `.github/workflows/android-build.yml` builds a debug preview APK. It uses JDK 17, Gradle 9.6.0, Android SDK Platform `android-37.0` and Build Tools `36.0.0`, which match the AGP 9.5.0 compatibility requirements. The workflow installs Gradle directly through `gradle/actions/setup-gradle` because this project does not include a Gradle Wrapper JAR. The debug package is `com.ssc27official.acs.preview` and checks the beta content channel.

1. Push the full repository to the `main` branch.
2. Open GitHub **Actions → Build ACS SSC27Official Android (Preview) → Run workflow**.
3. Download the `ACS-SSC27Official-preview-v1.2.0` artifact and install it.
4. The custom Bengali TTF is optional; the app falls back to the device's Bengali system font until an approved redistributable font is available.

The release workflow `.github/workflows/android-release.yml` builds and publishes the stable APK. It requires a persistent Android signing keystore in repository Actions secrets. Keep that keystore and passwords backed up; future APK updates must use the same signing identity.

## HTML content updates

The HTML app and the Android APK have separate version numbers. Changes to courses, HTML, styles, JavaScript and content data can be published as content ZIPs without releasing a new APK. Changes to native Android code, app permissions or native platform features still require an APK update.

- Debug/preview APKs check `update/beta.json`.
- Stable release APKs check `update/stable.json`.
- Both channels start from empty templates and therefore no remote update is available until a signed content release is published.
- The update workflow is `.github/workflows/publish-content.yml`. Publish to `beta` first, test the Preview APK, then publish the same or a newer verified content version to `stable`.
- The signed manifest includes the release asset URL, content version, minimum app version code, package size, SHA-256 checksum and release notes.
- A content-signing RSA private key is required in the repository Actions secret `CONTENT_SIGNING_PRIVATE_KEY_B64`. It must match the public key bundled in `app/src/main/assets/update/content-public-key.der.b64`. Never commit the private key.

## Developer preview HTML import

The **Preview Settings** page exposes a visible `Import HTML package (.zip)` control. It opens Android's document picker for a structured content ZIP. The app validates the ZIP structure, content version and required assets before staging it. Google Sans Flex is required; the optional ACS Bengali TTF is not required and the device system font is used as a fallback. The older seven-tap footer gesture remains available as a backup. The stable release build does not expose the importer.

The import feature is a preview convenience, not an authentication mechanism. Only import packages you created or trust.

## PC edition

Run `START_PC_VERSION.bat` from the repository root. Python 3 is required. The launcher downloads and SHA-256 verifies Google Sans Flex, starts a local HTTP server, and opens the shared `web/index.html`. The PC edition uses system Bengali fonts and does not package the Android-only Bengali TTF.

## Content release signing

The repository ZIP includes the public verification key, but **not** the content-signing private key. Add the separately supplied base64 private key as the GitHub Actions repository secret `CONTENT_SIGNING_PRIVATE_KEY_B64`. Save a secure offline backup; replacing the signing key requires a new APK with a corresponding public key.

## Current M3 Expressive and learning experience

Version 1.2.0 applies a full responsive Material 3 Expressive-inspired web design system to the shared HTML screens: home, course library, subject, chapter, class list, global search, saved classes, watch history, player and settings. It uses semantic light/dark roles, ACS amber primary/coral secondary/blue tertiary scheme, tonal surface levels, expressive shape hierarchy, CSS motion, high-contrast and reduced-motion options. Wide screens use a navigation drawer, tablets use a compact rail and phones use a five-destination bottom bar. The current brand colors are curated semantic role values, not claimed to be a direct Material Theme Builder export. Android 12+ wallpaper-derived dynamic roles are injected where supported. This is a hybrid WebView web-layer implementation, not native Jetpack Compose MaterialExpressiveTheme or Compose MotionScheme.

The shared HTML includes cross-course search, bookmarks, watch history, local class completion, share actions, appearance preferences and local-data controls. The 356 FRB/Academic class records and existing embedded video/slide handling are preserved. Native notifications, launcher shortcuts and fully verified Android App Links remain later native integration tasks.

## Important release checks

- A source/ZIP audit is not an Android build. Build and install the preview APK before publishing.
- Test on a physical Android phone as well as WSA.
- If the previous test APK was signed with a different temporary debug key, Android may refuse an in-place update. Uninstall the older test copy before installing the first new preview/release app.
- The stable public APK must be signed with a persistent production keystore. Do not lose or replace it.
- Validate YouTube and Bunny playback on a real device; playback permissions are also controlled by the video owners/providers.
