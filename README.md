# ACS SSC27Official

**Academic Program 2026 Class 10 + SSC27 Final Revision Batch** — one organized learning library.

Version **1.2.0** · Android 7.0+ · Package `com.ssc27official.acs`

ACS SSC27Official is a hybrid Android and web learning app. Android hosts the shared HTML experience in a secure WebView; the same responsive web interface also runs on desktop.

## Features

- Academic Program 2026 and SSC27 Final Revision Batch libraries (356 class records).
- Subject, chapter and multipart lesson navigation.
- YouTube and Bunny Stream playback, inline class slides and related lesson parts.
- Material 3 Expressive-inspired responsive interface for phones, tablets and PCs.
- Global search, bookmarks, watch history, local completion and continue-learning state.
- Stable/Beta HTML content updater with signed manifests, SHA-256 verification, staging and rollback.
- Separate ACS Preview APK with a visible local HTML ZIP importer in Settings.

## Repository layout

- `android/` — Android WebView shell and native update manager.
- `web/` — shared HTML, CSS, JavaScript and course records.
- `scripts/` — validation and signed content-package publisher.
- `update/` — stable and beta update manifests.
- `.github/workflows/` — Preview build, Stable release and content publishing workflows.
- `design/` and `docs/` — design specification and release documentation.

## Build with GitHub Actions

No local Android Studio installation is required. Upload the full repository tree to the `main` branch, including the hidden `.github/` folder. Then use **Actions → Build ACS SSC27Official Android Preview → Run workflow** to produce the Preview APK.

For the public Stable APK, configure the permanent Android signing secrets listed in `README-FIRST.md`, then run **Actions → Build and publish ACS SSC27Official Stable APK** on `main`. The workflow verifies the APK signature and publishes the APK plus its SHA-256 checksum as GitHub Release `v1.2.0`. Never commit a keystore, password or private content-signing key.

## Content updates

HTML content updates are independent from APK releases. Publish to Beta first using **Actions → Publish ACS HTML content (Beta or Stable)**, test using the Preview APK, and publish approved content to Stable. The updater opens the currently working library first and downloads a signed package in the background. The actual remote updater only becomes active after the first signed content release is published and its manifest is committed. Native Android changes still require a new APK.

## Fonts and licensing

English uses Google Sans Flex, retrieved from its official release and checked against a pinned SHA-256 at build time. Bengali uses the Android device's system-font fallback by default. The optional custom Bengali TTF is deliberately excluded until its embedding and redistribution rights are confirmed.

## Important release notes

- The first production Stable APK must use a permanent Android signing keystore that is backed up and reused for every future APK update.
- The previous v1.0.2 public APK may have a different debug signing certificate. If Android rejects an in-place update, the old test copy must be removed before installing the first production-signed APK; local app data may be lost.
- The updater changes HTML/CSS/JS/content only. It does not update native Android code.
- Validate the exact release APK on a physical Android device before broad distribution.

See [`README-FIRST.md`](README-FIRST.md) for the complete GitHub.com setup, signing and release procedure.
