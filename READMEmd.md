# ACS SSC27Official

<p align="center">
  <strong>Academic '26 Class X &amp; FRB '27 — one organized class library.</strong>
</p>

<p align="center">
  <a href="https://github.com/cloudphoneriyad/com.ssc27official.acs/actions">
    <img src="https://img.shields.io/github/actions/workflow/status/cloudphoneriyad/com.ssc27official.acs/build-apk.yml?branch=main&style=for-the-badge&label=Android%20Build" alt="Android build status">
  </a>
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0 or later">
  <img src="https://img.shields.io/badge/Package-com.ssc27official.acs-3B82F6?style=for-the-badge" alt="Application ID">
</p>

<p align="center">
  <a href="https://t.me/SSC27Official">Telegram Community</a> ·
  <a href="https://github.com/cloudphoneriyad/com.ssc27official.acs/actions">Builds</a> ·
  <a href="https://github.com/cloudphoneriyad/com.ssc27official.acs/releases">Releases</a>
</p>

---

## About

**ACS SSC27Official** is an Android class-library app that brings two Science course collections together in one place:

- **Academic Program 2026 — Class 10**
- **SSC27 Final Revision Batch (FRB27)**

Classes are arranged by course, subject, chapter and part, making it easier to find a particular lesson without searching through long chat histories.

## Features

### Course library

- Separate Academic Program 2026 and FRB27 collections.
- Subject-wise and chapter-wise organization.
- Multipart lessons grouped in sequence.
- Search and navigation through the class library.

### In-app video player

- YouTube playback inside the app.
- Bunny Stream iframe playback inside the app.
- The provider's own playback controls are retained.
- Related parts can be selected from the same watch screen.
- Fullscreen playback support.

### Class materials

- Slide and PDF links when available.
- Expandable materials section below the class information.
- Inline document preview where supported.
- An **Open** control to reveal the attached material without leaving the class screen.

### Interface

- Material 3 Expressive-inspired design.
- Dark and light themes.
- Bengali-friendly typography and layout.
- ACS splash screen and circular ACS launcher icon.
- Smooth navigation and page transitions.

## Video screen

The class watch screen follows this layout:

1. Video player at the top.
2. Class title and course name below the player.
3. An expandable slides section when materials are available.
4. Other parts of the same lesson below the materials.

Selecting another part changes the video in the same watch screen. YouTube and Bunny controls are provided by their respective players; the app does not add duplicate play/pause controls.

## Playback notes

The Android app uses a WebView to display the bundled class library and video players.

### YouTube

The bundled page is loaded with `WebView.loadDataWithBaseURL()` using the app's HTTPS origin so the embedded YouTube player receives an origin/referrer context. Some individual videos may still have embedding disabled by their uploader.

### Bunny Stream

The original legacy `iframe.mediadelivery.net/embed/...` class URLs are retained. Bunny iframe requests use a separate `no-referrer` policy to reproduce the behavior of the previously working standalone HTML page. Any Bunny library-level domain, token or direct-URL restrictions are controlled by the video owner and can still affect playback.

Playback also depends on internet access and the Android System WebView/Chrome component installed on the device.

## Android compatibility

| Setting | Value |
|---|---|
| App name | ACS SSC27Official |
| Application ID / namespace | `com.ssc27official.acs` |
| Current version | `1.0.2` |
| Version code | `3` |
| Minimum Android | Android 7.0 (API 24) |
| Compile SDK | Android 17 (API 37.0) |
| Target SDK | API 37 |
| Language | Java |
| Web UI | HTML, CSS and JavaScript in Android WebView |
| JDK | 17 |
| Android Gradle Plugin | 9.5.0 |
| Gradle | 9.6.0 |

Android 7.0 is the minimum OS version configured by the project. Actual playback support depends on the device's WebView implementation and version; very old, unupdated WebView components may have limitations.

## Repository layout

The repository stores the Android Studio project in a ZIP archive. The GitHub Actions workflow extracts it and builds the APK in a hosted runner.

```text
com.ssc27official.acs/
├── .github/
│   └── workflows/
│       └── build-apk.yml
├── ACS_SSC27Official_Android_Project.zip
└── README.md
```

Inside `ACS_SSC27Official_Android_Project.zip`:

```text
ACS_SSC27Official_Android_Project/
├── app/
│   └── src/main/
│       ├── assets/index.html
│       ├── java/com/ssc27official/acs/
│       │   ├── MainActivity.java
│       │   └── SplashActivity.java
│       ├── res/
│       └── AndroidManifest.xml
├── build.gradle
├── settings.gradle
├── gradle.properties
└── gradle/
```

## Build with GitHub Actions

You do not need Android Studio or a powerful local computer to produce the debug APK. The repository includes a GitHub Actions workflow that builds the project on a GitHub-hosted runner.

1. Open the repository's [Actions page](https://github.com/cloudphoneriyad/com.ssc27official.acs/actions).
2. Select **Build ACS SSC27Official APK**.
3. Wait for the workflow to complete successfully.
4. Open the successful run's **Summary** page.
5. Under **Artifacts**, download `ACS-SSC27Official-debug-APK`.
6. Extract the downloaded artifact ZIP and locate `app-debug.apk`.

The project build output path is:

```text
app/build/outputs/apk/debug/app-debug.apk
```

To build locally, open the extracted `ACS_SSC27Official_Android_Project` directory in Android Studio with the required Android SDK and JDK installed, then run:

```bash
./gradlew assembleDebug
```

On Windows, use:

```bat
gradlew.bat assembleDebug
```

## Install

1. Download the APK artifact from a successful Actions run or from the [Releases page](https://github.com/cloudphoneriyad/com.ssc27official.acs/releases).
2. Extract the artifact ZIP if you downloaded it from Actions.
3. Open `app-debug.apk` on the Android device.
4. Approve the install prompt for the file manager or browser if Android asks.

## Releases

Published versions and APK downloads will be listed on the repository's [GitHub Releases page](https://github.com/cloudphoneriyad/com.ssc27official.acs/releases).

The current project version is **1.0.2**. The current Actions workflow produces a debug-signed APK for direct testing/distribution.

## Signing and updates

The debug APK is signed with the debug signing configuration used by the build environment. If a fresh GitHub runner generates a different debug key, Android may reject an update over an APK signed with a previous key. For consistent in-place updates, configure a persistent release signing key and keep it secure. Do not commit signing keys or passwords to this repository.

## Known limitations

- Internet access is required for streaming videos and loading online resources.
- Individual YouTube videos may disallow embedded playback.
- Bunny playback may be affected by the video's library security settings.
- Playback depends on the installed Android System WebView/Chrome component.
- The current automated workflow produces a debug APK, not a Play Store production bundle.

## Community and support

For class-link issues, discussion and updates, join the **SSC27Official Telegram group**:

<p align="center">
  <a href="https://t.me/SSC27Official">
    <img src="https://img.shields.io/badge/Telegram-Join%20SSC27Official-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Join SSC27Official on Telegram">
  </a>
</p>

## Credits

- **ACS Future School** — ACS branding and course references.
- **YouTube** — video hosting and embedded playback.
- **Bunny Stream** — video hosting and iframe playback.
- **Android / Google** — Android platform and development tools.
- **SSC27Official Tech** — application development, class organization and maintenance.

Third-party names, logos, trademarks, videos and educational materials remain the property of their respective owners. This repository does not claim ownership of third-party content.

## License

No open-source license is currently declared for this repository. Unless a license is added, all rights to the original project code and branding are reserved by their respective owners. Third-party materials remain subject to their own terms and rights.

---

<p align="center">
  <strong>Made with care by SSC27Official Tech ❤️</strong>
  <br>
  <a href="https://t.me/SSC27Official">t.me/SSC27Official</a>
</p>
