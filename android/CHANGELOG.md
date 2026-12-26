# Changelog

## 1.2.0 — Complete shared M3 Expressive learning experience

- Added a responsive Material 3 Expressive web design system across home, course, subject, chapter, search, saved, history, player and settings screens.
- Added ACS brand semantic color roles (amber primary, coral secondary, blue tertiary), light/dark surface roles, optional Android wallpaper-derived roles, high contrast and reduced motion.
- Added responsive desktop drawer, tablet rail and five-destination phone navigation.
- Added cross-course search, bookmarks, watch history, local completion, share actions and appearance settings.
- Added expressive hero/course/subject cards, chapter interactions, player toolbar, slide/related-part styling, and reduced-motion-aware transitions.
- Preserved the 356 course records and existing embedded video / slide handling.
- Standardized English typography on Google Sans Flex v6.000; Bengali font remains an optional, separately supplied Android asset.
- Aligned Android and HTML baseline to version 1.2.0 / versionCode 15.



## 1.1.2 — Anonymous typography labels
- Removed personal-name references from the app UI, HTML, CSS font-family labels, asset filenames and setup documentation.
- Renamed the Android Bengali font asset to `acs_bengali.ttf` and its CSS family to `ACS Bengali`; the font binary itself is supplied separately and is not modified.
- Kept Google Sans Flex as the English font and preserved the Material 3 Expressive redesign and content update system.
- Bumped Android versionCode to 14 and content version to 1.1.2.


## 1.1.0 — Hybrid content foundation (planned release candidate)
- Introduced signed stable/beta HTML content manifests and a SHA-256 verified content package updater.
- Added app-private staging, next-launch activation and previous-content rollback.
- Added `WebViewAssetLoader` for app-origin local resources.
- Added a debug-only hidden local HTML ZIP importer.
- Separated debug preview application ID (`.preview`) from the public stable app ID.
- Standardized English typography on Google Sans Flex v6.000, fetched from the official release and SHA-256 verified.
- Added optional Android 12+ wallpaper-derived dynamic color roles, with the ACS brand palette as fallback.
- Preserved the existing course catalogue, embedded video logic, slides, splash screen and system-bar inset implementation.

## 1.0.10 — Bolder type refinement
- Corrected the OPPO font weight declaration and raised text weight emphasis.
- Retained the supplied Bengali font.
- Refined Material 3 Expressive-inspired typography, shapes and motion.

Older release details are retained in the previous version archives.

## v1.1.1 — ACS Material 3 Expressive visual redesign
- Applied a cohesive ACS brand-derived M3 semantic palette: amber primary, coral secondary, blue tertiary, with dedicated light and dark tonal roles.
- Replaced the former forest-green hero with primary/secondary/tertiary container blending.
- Updated navigation, cards, search, chapter groups, player panels and controls to use semantic surface/container roles.
- Added expressive selection/action motion and refined shape hierarchy; decorative animation respects reduced-motion settings.
- Updated the browser theme-color meta value when the native theme bridge synchronizes.
