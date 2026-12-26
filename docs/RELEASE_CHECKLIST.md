# ACS SSC27Official v1.2.0 release checklist

## Before beta content publication

- [ ] Review `web/index.html`, `web/css/m3-expressive-system.css`, JSON and asset changes.
- [ ] Confirm FRB/Academic record counts, IDs, URLs, ordering, dates, source tags and slide links.
- [ ] Review Material 3 semantic role colors in Light and Dark modes.
- [ ] Verify ACS amber primary, coral secondary and blue tertiary source roles; do not add isolated decorative hex values to components.
- [ ] Verify device wallpaper colors on Android 12+ and ACS fallback colors on older Android / PC.
- [ ] Test desktop drawer, tablet rail, phone bottom navigation and the combined All courses page.
- [ ] On tablet, verify exactly one of FRB / Academic is highlighted after opening either course; check the inset active rail.
- [ ] In Preview Settings, verify the visible Import HTML package button opens the file picker and is absent from Stable.
- [ ] Import a content ZIP containing `index.html`, `content-version.json` and Google Sans Flex; confirm Bengali system fallback works when no approved `acs_bengali.ttf` is included.
- [ ] Test Home, Courses, course detail, subject, chapter expansion, global search, Saved, History, Player and Settings.
- [ ] Test bookmarks, continue learning, local completion, clear local data and share/clipboard fallback.
- [ ] Verify Google Sans Flex English and Bengali system-font fallback; do not bundle the supplied custom Bengali TTF until redistribution rights are confirmed.
- [ ] Check contrast pairs, keyboard focus, accessible button labels and reduced-motion settings.
- [ ] Run `python scripts/validate_project.py`, Python compilation, YAML validation and content publisher signature tests.
- [ ] Publish beta content and install the Preview APK on WSA plus a physical Android phone.
- [ ] Test app startup, status/navigation insets, system bars, back navigation, fullscreen, YouTube, Bunny, slides and orientation.
- [ ] Test offline launch, interrupted downloads, invalid signatures, incorrect hashes, unsafe ZIP entries and rollback.

## Before stable content publication

- [ ] Beta has passed real-device review.
- [ ] Stable manifest points to a public HTTPS GitHub Release asset.
- [ ] Stable manifest signature and package SHA-256 verify.
- [ ] Minimum app version code matches the Android updater baseline.
- [ ] Existing active content remains available until the staged version is verified.

## Before stable APK publication

- [ ] APK versionCode is increased and versionName is updated.
- [ ] APK is signed with the permanent production keystore; record its certificate SHA-256 and confirm it is the intended long-term identity.
- [ ] APK signing keystore and passwords have secure offline backups.
- [ ] Public font and asset licenses have been reviewed.
- [ ] Run clean install and update install tests.
- [ ] Verify app ID, target/minimum SDK and stable content channel.
- [ ] Install and test the exact release artifact on a physical device; WSA-only testing is insufficient for system-bar/dynamic-color validation.

## Known boundaries

- The shared UI is an M3 Expressive-inspired HTML/CSS implementation inside Android WebView, not a native Compose `MaterialExpressiveTheme` app.
- Native notifications, launcher shortcuts and verified Android App Links are not implemented by the current web layer.
- Dynamic wallpaper colors require supported Android system resources and native bridge support; other environments use ACS colors.
- The supplied Bengali TTF metadata indicates Android-only/non-PC use. Confirm redistribution rights before publishing the font in a public APK/content ZIP.
- Older debug APKs may use temporary debug signing keys. If the certificate differs, uninstall the old preview before installing the new preview APK. Never change the permanent stable signing key.
- A passing source validator is not proof of APK compilation, physical-device compatibility or video-provider availability.
