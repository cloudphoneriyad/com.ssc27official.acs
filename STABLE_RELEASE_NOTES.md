# ACS SSC27Official v1.2.0 — Stable release source

## Included changes

- Stable app configuration: `com.ssc27official.acs`, versionName `1.2.0`, versionCode `15`, stable content channel.
- Tablet navigation active state now highlights only the selected Academic or FRB destination.
- Tablet/desktop active navigation indicator is inset from the leading edge for clearer spacing.
- Settings includes live content-update status, a functional manual check bridge, and a restart action for staged content.
- Preview Settings includes a visible **Import HTML package (.zip)** control. The importer remains debug/Preview-only; Stable does not expose it.
- Preview and remote content packages require `index.html`, `content-version.json` and Google Sans Flex. The custom ACS Bengali TTF is optional until redistribution rights are confirmed; the system Bengali font is the fallback.
- Stable release workflow requires a permanent Android signing keystore supplied through GitHub Actions Secrets.

## Validation performed for this source package

- `python scripts/validate_project.py` — pass.
- JavaScript inline syntax check — pass.
- All GitHub Actions workflow YAML parsed — pass.
- Update/design JSON parsed — pass.
- Course database integrity — 113 FRB + 243 Academic = 356 records.
- ZIP integrity check — performed after packaging.

## Not performed

- An Android APK was not compiled in this environment because Android SDK/Gradle were unavailable.
- No GitHub commit, Actions run or GitHub Release was created from this environment.
- The Stable workflow still requires the repository to be updated to this source tree and all four Android signing secrets to be configured.
- Physical Android device testing remains required.
