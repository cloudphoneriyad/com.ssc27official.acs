# Local Bengali font placement

Before building Android or publishing HTML content packages, copy the approved Android Bengali font into:

`app/src/main/assets/fonts/acs_bengali.ttf`

The font binary is not included in the repository starter ZIP. The Android Gradle build and the content publisher intentionally stop if it is missing. The desktop edition does not include this file.

The supplied file metadata identifies Indian Type Foundry copyright and includes a note restricting use to Android/non-PC environments. Metadata is not a redistribution licence. Confirm that the exact file may be embedded and redistributed in a public APK/content ZIP before publishing it. If that permission cannot be confirmed, replace it with a Bengali font carrying a suitable open licence and update the attribution.
