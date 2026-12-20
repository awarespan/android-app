# AWARESPAN Android adaptive layout

The Android UI chooses its navigation presentation from the **available app-window width in dp**. It must not infer a layout from a phone/tablet label, physical display resolution, or model name. This allows rotation, split-screen, freeform windows, foldables, and display scaling to use the layout that fits the actual app window.

| Available width | Navigation presentation |
|---|---|
| Below 600dp | Compact bottom bar |
| 600dp to below 840dp | Medium vertical navigation rail |
| 840dp and wider | Expanded persistent sidebar |

The responsive navigation shell retains the AWARESPAN visual language in DESIGN.md: Void Black / Carbon surfaces, Ember Orange selection, sharp geometry, and monospaced operational labels.

The compact layout keeps the existing bottom bar on top-level destinations and hides it on nested detail pages. Medium and expanded windows retain the side navigation on detail pages so a user can move between sections while using the wider window.

## Platform behaviour

- Navigation remains a native Compose component and uses the Android window's current constraints.
- System insets are respected; the compact bar sits above gesture navigation.
- Window-size changes recompute the mode without requiring a device-type check.
- Navigation actions keep the existing NavController single-top and saved-state behaviour.
- Clickable navigation entries remain keyboard-focusable through Compose's interaction semantics.

## Validation

- JVM unit tests cover the 599dp, 600dp, 839dp, and 840dp boundaries.
- Android 17 (API 37.0) is the required emulator lane and renders each navigation presentation, saving screenshots as CI artifacts.
- These tests validate navigation chrome and width classification. They validate the navigation chrome on Android 17 emulator images, not every page's multi-pane content or real fold posture. The non-blocking Android 18 Beta lane uses Google's Dev preview emulator image while building the app against Android 17.0. This checks runtime compatibility but does not yet compile or target the Android 18 preview SDK.
