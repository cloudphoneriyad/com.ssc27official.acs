# HTML content update process

## Stable and beta channels

- The public release APK reads `update/stable.json`.
- Debug preview APKs read `update/beta.json` and use package ID `com.ssc27official.acs.preview`, isolating their app-private content store from the stable app.
- Each manifest references a GitHub Release ZIP asset and is signed with an RSA SHA-256 content-signing key.
- The APK has the corresponding public key. The private key belongs only in GitHub Actions Secrets.

## Prepare and publish

1. Edit the canonical shared web app under `web/` (normally `web/index.html`, `web/content-version.json` and any future CSS/JS/data assets).
2. Ensure `android/app/src/main/assets/fonts/acs_bengali.ttf` exists and that redistribution rights are confirmed before publishing it.
3. Commit and push the web changes to `main`.
4. Open Actions → Publish ACS HTML content (Beta or Stable) → Run workflow.
5. Pick a new semantic content version, such as `1.0.1`, choose `beta`, and enter release notes. Version must increase independently within each channel.
6. The workflow downloads Google Sans Flex v6.000, verifies its archive hash, packages the web content and Bengali font, computes the content ZIP SHA-256, signs a canonical manifest and publishes the package as a GitHub Release asset. It commits the updated `update/beta.json`.
7. Install the debug Preview APK and test the beta update. Alternatively, use the seven-tap app-information-line gesture in the Preview APK to import a locally built content ZIP.
8. After testing, run the same workflow with a new higher version number and choose `stable`. The public APK then receives the stable content on its next update check.

## Runtime behaviour

1. App opens the currently active local HTML immediately.
2. It checks the current channel manifest in the background.
3. It verifies signature, channel, minimum app version, release URL host, file size and SHA-256.
4. It safely extracts allowed files into a staged app-private version folder.
5. Next app launch activates the candidate as a trial.
6. The HTML calls `SSC27Android.contentLoaded()` when its window load completes.
7. If a trial does not confirm load by the next launch, the previous content version is restored.

The updater checks on app launch; it does not run continuously while the app is closed. Content updates can change HTML/CSS/JS/data, not native Java code, permissions or other APK-level capabilities.
