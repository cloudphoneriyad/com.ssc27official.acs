# ACS SSC27Official v1.2.0 — Stable APK release package

This ZIP is the complete repository source for building and publishing **only the signed Stable APK**. It does not include a Preview APK workflow or a Debug APK workflow. The Android release workflow runs `:app:assembleRelease`, verifies the APK signature, calculates SHA-256, and publishes the APK to GitHub Releases.

## 1. Upload this repository source

1. Keep your existing backup branch.
2. Upload the contents of this ZIP to the repository root on your `stable-v1.2.0` working branch. Include the hidden `.github` folder.
3. The root must contain `android/`, `web/`, `scripts/`, `update/`, `design/`, `docs/`, `.github/`, `README.md`, and this file.
4. The only Android APK workflow in this package is `.github/workflows/android-release.yml`. The HTML content publisher is `.github/workflows/publish-content.yml` and is for future HTML updates, not APK builds.
5. Remove obsolete ZIP-based build workflows and old project archives after confirming the new source is present.
6. Review the changes, then merge the tested `stable-v1.2.0` branch into `main` before running the Stable release workflow. The release workflow intentionally refuses to publish from another branch.

## 2. Configure permanent Android APK signing

Create one permanent Android release keystore on your own PC and back it up securely. Never commit the keystore or passwords. In the repository, open **Settings → Secrets and variables → Actions** and add:

- `ACS_ANDROID_KEYSTORE_B64`
- `ACS_ANDROID_KEYSTORE_PASSWORD`
- `ACS_ANDROID_KEY_ALIAS`
- `ACS_ANDROID_KEY_PASSWORD`

Example PowerShell commands to create the keystore and Base64 secret value (choose and securely store your own passwords):

```powershell
keytool -genkeypair -v -keystore acs-ssc27-release.jks -alias acs-ssc27-release -keyalg RSA -keysize 4096 -validity 10000
$bytes = [IO.File]::ReadAllBytes('.\acs-ssc27-release.jks')
[Convert]::ToBase64String($bytes) | Set-Content -NoNewline -Encoding ascii '.\acs-release-keystore-b64.txt'
```

Use the same keystore for every future Stable APK update. The content-signing key used for HTML manifests is separate from the Android APK keystore.

## 3. Publish the Stable APK

1. Merge the reviewed source branch into `main`.
2. Confirm the four Android signing secrets are configured.
3. Open **Actions → Build and publish ACS SSC27Official Stable APK → Run workflow**.
4. Enter release notes and run it on `main`.
5. The workflow validates the repository, builds `assembleRelease`, verifies the APK signature, calculates SHA-256, and creates GitHub Release `v1.2.0` with the APK and checksum.

The workflow does not build or publish a Debug/Preview APK. It requires a permanent signing keystore. If an older installed APK was signed with a different certificate, Android may reject an in-place update; do not uninstall an existing app until its local data is backed up.

## 4. Future HTML content updates

The Android APK and HTML library have separate version numbers. After the Stable APK is released, `.github/workflows/publish-content.yml` can publish signed HTML/CSS/JavaScript content packages to GitHub Releases and update `update/stable.json`. This future content publishing workflow requires the separate `CONTENT_SIGNING_PRIVATE_KEY_B64` Actions secret. The Android app verifies the signed manifest and package SHA-256 before staging content. HTML updates do not update native Android code.

The current stable and beta manifests are templates until a signed content package is published. Do not claim automatic content updates are live before the first Stable content package has been published and tested.

## 5. Fonts and device testing

English uses Google Sans Flex, downloaded from the official Google Fonts release and checked against a pinned SHA-256 at build time. The custom Bengali TTF is excluded until redistribution rights are confirmed; the app uses the Android system Bengali font fallback.

After downloading the APK from GitHub Releases, test installation and first launch on a physical Android device. Check tablet navigation selection, left-rail indicator spacing, status/navigation insets, rotation, fullscreen video, YouTube/Bunny playback, slides, offline opening, light/dark theme, and saved learning data.

## Version

- App version: `1.2.0`
- Android versionCode: `15`
- Stable application ID: `com.ssc27official.acs`
- Minimum Android: 7.0 / API 24
- Bundled HTML content version: `1.2.0`
