# Diorama – Android app (PICO Spatial SDK)

## What it does now
Three windows:
- **Main** (`DefaultWindowContainer`, id from manifest): title, tagline, *Show diorama* / *Show sources* buttons.
- **Diorama** (`WindowContainer(id = "Diorama", form = Form.Volumetric)`, left of Main): `SpatialView` + ECS scene.
  Hierarchy `placementOwner (identity) -> fittedRoot (one uniform fit) -> base plate (MeshResource.createBox) + model`.
  The model (`assets/box.usdz`, `Entity.loadSuspend`) is scaled to an 18 cm footprint and stands on the base;
  `fitIntoView` then scales the whole scene to 85 % of the SpatialView on every axis. Logs under tag `DioramaScene`.
- **Sources** (`WindowContainer(id = "Sources")`, right of Main): lists `SceneContent.sources`.
Diorama and Sources open on launch via `LocalSpatialNavigator`.

## Why this structure
Scaffolded with `pico-cli project create --template planar` (SDK 6.3.4), following the
official "Create the first PICO Spatial SDK spatial app" quickstart. `SpatialModelView`
is the shortest public path to show a standalone model; move to `SpatialView` + ECS
(`Entity.loadSuspend`) once models need per-entity animation, placement or interaction
(the scene plan / timeline features).

## Key files
- `app/src/main/java/com/diorama/app/Main.kt` – app entry: window container + `PicoTheme`.
- `app/src/main/java/com/diorama/app/content/HomePage.kt` – main window content (text, buttons).
- `app/src/main/java/com/diorama/app/content/DioramaPage.kt` – 3D scene: build, place on base, fit into view, dispose.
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
1. Scene plan (JSON) -> several models placed on the base.
2. Timeline control that drives entity transforms.
