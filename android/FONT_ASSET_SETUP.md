# Optional Android Bengali font placement

The app currently uses the Android device's Bengali system-font fallback by default (for example, Noto Sans Bengali or the manufacturer's Bengali font). Google Sans Flex is used for English and is fetched by the Android build workflow.

A custom Bengali face may be added at:

`app/src/main/assets/fonts/acs_bengali.ttf`

Only add and distribute the supplied custom TTF after confirming that its licence explicitly permits embedding and redistribution in the APK and downloadable HTML content packages. The current Library font metadata identifies Indian Type Foundry copyright and includes an Android-only/non-PC use note; that metadata is not a redistribution licence. The font binary is intentionally excluded from the public repository and release package unless permission is confirmed.

The HTML content package and Preview importer do not require this optional font. If it is absent, the CSS font stack falls back to the device's Bengali system font. The PC edition always uses the system Bengali font.
