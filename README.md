# ACS SSC27Official

**Academic '26 Class X & FRB '27 — one organized class library.**

ACS SSC27Official is a hybrid Android/WebView learning library with a responsive shared HTML interface and a signed GitHub content updater.

## Features

- Academic Program 2026 and SSC27 Final Revision Batch class libraries.
- 356 preserved class records: 113 FRB and 243 Academic.
- Organized subjects, chapters, classes and multipart recordings.
- YouTube and Bunny playback with slide support.
- Material 3 Expressive-inspired interface, light/dark themes and responsive tablet/desktop layouts.
- Search, bookmarks, watch history and completion tracking.
- Signed HTML content updates, SHA-256 verification, staged activation and rollback foundation.

## Stable Android release

- Version: **1.2.0** (versionCode 15)
- Package: `com.ssc27official.acs`
- Minimum Android: 7.0 (API 24)
- Release workflow: `.github/workflows/android-release.yml`
- The workflow builds **only the signed Release APK** and publishes it to GitHub Releases. It does not publish Preview or Debug APKs.

See [`README-FIRST.md`](README-FIRST.md) for repository upload, signing-secret setup and Stable release instructions.

## HTML updates

HTML/CSS/JavaScript content can be published separately from the APK through `.github/workflows/publish-content.yml`. The first signed Stable content package and manifest must be published before automatic content updates can deliver new content. Native Android changes still require a new APK.

## Font licensing

English uses Google Sans Flex from its official Google Fonts release. The optional custom Bengali font is not included until redistribution rights are confirmed; Android's system Bengali font is used as fallback.

## Privacy and attribution

No personal-name credit is displayed in the app or shared HTML interface.
