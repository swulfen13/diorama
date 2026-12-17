# Diorama – Android app (PICO Spatial SDK)

## What it does now
Two planar windows:
- **Main** (`DefaultWindowContainer`, id from manifest): title, tagline, one 3D model
  (`assets/box.usdz`, `SpatialModelView`) and a *Show sources* button.
- **Sources** (`WindowContainer(id = "Sources")`, placed right of Main via `Placement.right`):
  lists `SceneContent.sources`. Opened on launch and by the button via `LocalSpatialNavigator`.

## Why this structure
Scaffolded with `pico-cli project create --template planar` (SDK 6.3.4), following the
official "Create the first PICO Spatial SDK spatial app" quickstart. `SpatialModelView`
is the shortest public path to show a standalone model; move to `SpatialView` + ECS
(`Entity.loadSuspend`) once models need per-entity animation, placement or interaction
(the scene plan / timeline features).

## Key files
- `app/src/main/java/com/diorama/app/Main.kt` – app entry: window container + `PicoTheme`.
- `app/src/main/java/com/diorama/app/content/HomePage.kt` – main window content (text, model, button).
- `app/src/main/java/com/diorama/app/content/SourcesPage.kt` – Sources window content.
- `app/src/main/java/com/diorama/app/content/SceneContent.kt` – scene objects + window IDs (`Main` must match the manifest).
- `app/src/main/java/com/diorama/app/platform/` – `SpatialApplication` (launches `mainApp`) and `LaunchActivity`.
- `app/src/main/AndroidManifest.xml` – window container metadata (size, style, scale).
- `app/build.gradle.kts` – Spatial BOM deps; `noCompress` for `usdz`/`glb`/`bundle`.

## Rules
- All 2D UI uses SpatialUI (`com.pico.spatial.ui.*`) inside `PicoTheme`; colors/typography via
  `PicoTheme.colorScheme.*` / `PicoTheme.typography.*`. No Material/Material3.
- No API keys in the APK – Claude calls go through a proxy.

## Build & run
Gradle needs JDK 17–21 (Android Studio's bundled JBR 25 is too new):

```bash
export JAVA_HOME="$HOME/.pico/primer-cli/jdk/jdk-21.0.13.1+2"   # or any JDK 21
./gradlew assembleDebug
pico-cli emulator start --avd Diorama_Emulator
pico-cli app install app/build/outputs/apk/debug/app-debug.apk
pico-cli app launch com.diorama.app
```

If the window does not appear after the very first launch right after emulator boot,
restart the app once: `pico-cli shell "am force-stop com.diorama.app" && pico-cli app launch com.diorama.app`.

## Next steps
1. Volumetric/stage container for the diorama itself.
2. Switch the model to `SpatialView` + ECS so a scene plan can place several models.
3. Timeline control that drives entity transforms.
