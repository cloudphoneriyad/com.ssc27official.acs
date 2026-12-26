# ACS SSC27Official — Material 3 Expressive Design System

## Implementation scope

The app is a hybrid Android application: the Android shell owns system integration, while one shared HTML/CSS/JavaScript learning experience runs in Android WebView and desktop browsers. This design system is implemented in the shared web UI. It is **not** a native Jetpack Compose `MaterialExpressiveTheme`, and it does not claim that browser CSS uses Compose-only `MotionScheme` or native shape-morph APIs.

## Primary design references

- Material 3: https://m3.material.io/
- Material 3 in Jetpack Compose: https://developer.android.com/develop/ui/compose/designsystems/material3
- Material Color Utilities (HCT, tonal palettes and schemes): https://github.com/material-foundation/material-color-utilities
- Material motion scheme: https://developer.android.com/reference/kotlin/androidx/compose/material3/MotionScheme
- Material 3 Figma community kit: https://www.figma.com/community/file/1035203688168086460/material-3-design-kit
- Essentials (feature-oriented native Compose app reference): https://github.com/sameerasw/essentials
- Clash Nyanpasu (Material You theme/customization and responsive navigation reference): https://github.com/libnyanpasu/clash-nyanpasu

The references inform layout, state, motion and theme architecture. This project does not copy their branding or bundle their source code. The Figma kit is a design reference; components in this project are implemented in HTML/CSS/JS.

## Color architecture

The system uses semantic roles rather than assigning isolated colors to individual controls. Core roles include primary/on-primary/primary-container/on-primary-container, secondary and tertiary counterparts, background, surface, surface-container levels, on-surface, on-surface-variant, outline, inverse roles and error/success/warning states.

### ACS Expressive default theme

The brand source accents are derived from the ACS logo artwork:

- Primary source accent: amber `#F0A020`.
- Secondary source accent: coral `#F04050`.
- Tertiary source accent: blue `#0090E0`.

The light and dark role values are curated tonal values aligned with the Material role model. They are **not** represented as a direct Material Theme Builder export. Components consume these semantic variables and should not add new unrelated hard-coded colors.

### Material You / device dynamic colors

On supported Android versions (Android 12 / API 31 and later), the native bridge may provide wallpaper-derived Android system palette roles. The web layer maps them into the same semantic CSS variables. ACS brand colors remain the fallback on Android 7–11, desktop browsers, and devices where the system palette API is unavailable. Users can choose System, Light or Dark appearance; supported Android devices can optionally choose device colors.

## Surface and elevation

Use a deliberate tonal surface ladder: background → surface → surface-container-low → surface-container → surface-container-high → surface-container-highest. Prefer tonal elevation and subtle borders over heavy shadows. Reserve stronger elevation for modal player surfaces, floating navigation and transient menus.

## Shape language

- Featured hero: extra-large asymmetric organic corners and layered color containers.
- Course cards: large asymmetric rounded rectangles with a restrained hover/press transformation.
- Subject tiles: medium/large shapes with distinct icon containers.
- Chapter groups: medium shapes that clearly distinguish collapsed and expanded states.
- Search fields, chips and primary actions: capsule/pill shapes.
- Icon tiles: varied circles and rounded squares.
- Dialog/player: large shape on desktop, full-screen treatment on narrow phones.

Shapes communicate hierarchy and interaction. They are not applied uniformly: content-heavy lesson rows and settings remain calm and readable. CSS transitions approximate the expressive shape/motion principles on the web; platform-native Compose morph APIs are not claimed to run inside WebView.

## Motion language

- Navigation/page changes: emphasized enter/exit transition.
- Chapter expansion: short reveal with chevron state change.
- Course cards: restrained lift/scale on hover and press.
- Hero artwork: low-amplitude ambient motion that never obscures text.
- Navigation: clear selected-state transition and shape change.
- Player dialog: backdrop fade and focused panel entrance.
- Settings: immediate, reversible selected-state feedback.

The UI supports `prefers-reduced-motion` and an in-app Reduced motion setting. Reduced-motion mode disables decorative animation and minimizes transition duration.

## Typography

- English/Latin: Google Sans Flex variable family, weight axis supported by the browser.
- Bengali: optional Android-only local Bengali font (`acs_bengali.ttf`), scoped to Bengali Unicode. Desktop uses platform Bengali fallback. The supplied font metadata includes Android-only/non-PC language; confirm licensing and redistribution rights before a public release.
- No personal-name credit is embedded in the app or HTML UI.

## Responsive navigation

- Wide desktop: persistent navigation drawer/sidebar.
- Tablet and compact desktop: narrow icon rail.
- Phone: five-destination bottom navigation (Home, Courses, Search, Saved, Settings).
- The Courses destination opens a combined chooser for FRB and Academic. The sidebar also exposes direct FRB and Academic shortcuts.
- Watch history is available from the home activity card and wide navigation.

## Screen inventory

1. **Home:** expressive hero, two course entry points, continue learning, bookmarks/history/completion metrics, guided path.
2. **Courses:** a combined chooser for FRB and Academic libraries.
3. **Course:** batch overview, course stats and subject cards.
4. **Subject:** subject context and chapter groups.
5. **Chapter/class list:** expand/collapse, class metadata, bookmark and completion controls.
6. **Global search:** queries both FRB and Academic titles, subjects, chapters, sources and parts.
7. **Saved:** bookmarked classes stored locally.
8. **History:** recently opened classes stored locally.
9. **Player:** existing YouTube/Bunny embed behavior, slides, related parts, bookmark, completion and share actions.
10. **Settings:** System/Light/Dark, ACS/device colors, high contrast, reduced motion, local data controls and content-update status.

## Shared app features

- Bookmarks, watch history and completion state use device-local storage; no student account is required.
- Continue learning resumes the most recently opened class.
- Share uses the native/browser share sheet where available and clipboard fallback where supported.
- Content update controls invoke the Android updater when the native bridge exists; browser-only PC mode clearly indicates that update checks belong to the Android shell.
- Content updates are separate from APK releases and are verified by signed manifests, ZIP SHA-256, safe extraction, staged activation and rollback.

## Accessibility and release quality

- Use labels for icon-only controls and visible focus states.
- Maintain readable contrast for text/action role pairs; automated checks cover key pairs, followed by visual/device review.
- Support keyboard search shortcut on desktop and native touch targets on phones.
- No essential information should rely on animation or color alone.
- Preserve class record IDs, URL values and order during visual updates.
- Test WebView and desktop browsers separately. A successful source validator is not proof of APK compilation or physical-device behavior.

## Known native work not included in the web redesign

Android notifications, launcher shortcuts, verified Android App Links and full native Compose UI are native-shell milestones. The current shared HTML design does not implement those capabilities by itself.
