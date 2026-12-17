# Diorama – Android app (PICO Spatial SDK)

## What it does now
Scene plan -> three windows:
- **Scene plan** (`scene/ScenePlan.kt`): JSON format v1, kotlinx.serialization, `ScenePlanParser.parse` never throws and
  validates (version, shapes box/sphere/model, positive sizes, position within ±0.15 m base, colors, model asset).
  Examples: `assets/scenes/mary_celeste.json` (default) and `assets/scenes/pompeii.json`. The current plan is the `PlanStore.plan`
  StateFlow (`content/SceneContent.kt`); `PlanStore.ask` answers a question in the background and switches every window
  to the new plan (timeline reset to 0, selection cleared; the Diorama window gets a fresh `SpatialView` via `key(plan)`).
- **Diorama** (`WindowContainer(id = "Diorama", form = Form.Volumetric)`, left of Main): `SpatialView` + ECS.
  `placementOwner (identity) -> fittedRoot (one uniform fit) -> base + objects`, built by `scene/SceneBuilder.kt`
  (meshes reused per shape+size, materials per color). Boxes/spheres are placed directly; `model` objects are loaded
  with `Entity.loadSuspend`, scaled to their planned footprint and stood on the base via visual bounds (code path not yet
  exercised by the example plan). `fitIntoView` scales the whole scene to 85 % of the SpatialView. Log tag `DioramaScene`.
- **Main** (`DefaultWindowContainer`): title, tagline, *Show diorama* / *Show sources*, question box (`QuestionPanel`:
  SpatialUI `TextField`, *Build diorama*, suggestion `ButtonChip`s, loading/offline note), timeline, info card.
- **Questions → plans** (`plan/`): `PlanRepository.answer` POSTs `{"question"}` to the proxy (`BuildConfig.PROXY_URL`) and
  validates the reply with `ScenePlanParser`; on any error, or without a proxy, `PlanMatcher` picks the bundled plan whose
  keywords match best (`BundledPlans`, default Mary Celeste). Proxy code: `../proxy/` (Cloudflare Worker).
- **Sources** (`WindowContainer(id = "Sources")`, right of Main): plan title, origin, sources.
Diorama and Sources open on launch via `LocalSpatialNavigator`.

## Why this structure
Scaffolded with `pico-cli project create --template planar` (SDK 6.3.4), following the
official "Create the first PICO Spatial SDK spatial app" quickstart. The 3D scene uses
`SpatialView` + ECS (`Entity.loadSuspend`) instead of `SpatialModelView` because the scene plan
and timeline need per-entity placement and animation. A volumetric window gives the scene real depth.

## Key files
- `app/src/main/java/com/diorama/app/Main.kt` – app entry: window container + `PicoTheme`.
- `app/src/main/java/com/diorama/app/content/HomePage.kt` – main window content (text, buttons, question box, timeline).
- `app/src/main/java/com/diorama/app/content/QuestionPanel.kt` – question field, suggestions, loading/offline status.
- `app/src/main/java/com/diorama/app/plan/` – `PlanCatalog.kt` (bundled plans + keyword matcher), `PlanRepository.kt`
  (proxy client with offline fallback; testable with injected fetch/asset readers).
- `app/src/main/java/com/diorama/app/content/InfoCard.kt` – explains the object tapped in the Diorama window (`SelectionState`).
- `app/src/main/java/com/diorama/app/scene/TimeDial.kt` – time dial math (angle per timeline position, twist/drag → time); the dial Entity is built in `SceneBuilder.buildDial`, its drag gesture lives in `DioramaPage`.
- `app/src/main/java/com/diorama/app/content/TimelinePanel.kt` – timeline slider; writes `TimelineState.position` (0..moments-1), snaps on release.
- `app/src/main/java/com/diorama/app/content/DioramaPage.kt` – Diorama window: build from plan, place models, fit, dispose.
- `app/src/main/java/com/diorama/app/scene/` – plan format/parser (`ScenePlan.kt`), Entity builder (`SceneBuilder.kt`) and
  timeline math (`Timeline.kt`: resolve moments per object, interpolate at a slider position).
- `app/src/test/.../scene/` – parser and timeline tests (`./gradlew testDebugUnitTest`).
- `app/src/main/java/com/diorama/app/content/SourcesPage.kt` – Sources window content.
- `app/src/main/java/com/diorama/app/content/SceneContent.kt` – window IDs (`Main` must match the manifest) + current plan.
- `app/src/main/java/com/diorama/app/platform/` – `SpatialApplication` (launches `mainApp`; debug builds accept
  `am broadcast -a com.diorama.app.SET_TIMELINE -p com.diorama.app --ef t 2.5` to set the timeline and
  `am broadcast -a com.diorama.app.SELECT -p com.diorama.app --es id mc_lifeboat` to select an object and
  `am broadcast -a com.diorama.app.ASK -p com.diorama.app --es q pompeii` to ask a question – one word, adb splits
  spaces) and `LaunchActivity`.
- `app/src/main/AndroidManifest.xml` – window container metadata (size, style, scale).
- `app/build.gradle.kts` – Spatial BOM deps; `noCompress` for `usdz`/`glb`/`bundle`; `BuildConfig.PROXY_URL` from
  `local.properties`.

## Live plans (proxy URL)
Deploy `../proxy/` (see its README), then add `diorama.proxyUrl=https://<worker>.workers.dev` to `local.properties`
(untracked) and rebuild. Empty/missing = offline mode with the bundled plans. Never put an API key into the app.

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
1. Deploy the proxy with a real key and try live plans (code done).
2. Model library so plans can use real models instead of boxes.
3. Narration of the current moment.
