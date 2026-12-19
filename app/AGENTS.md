# Diorama – Android app (PICO Spatial SDK)

## What it does now
Scene plan -> three windows:
- **Scene plan** (`scene/ScenePlan.kt`): JSON format v1, kotlinx.serialization, `ScenePlanParser.parse` never throws and
  validates (version, shapes box/sphere/model, built-in `model` kinds, positive sizes, position within ±0.15 m base, colors, model asset).
  Examples: `assets/scenes/austerlitz.json` (default), `assets/scenes/mary_celeste.json` and `assets/scenes/pompeii.json`. The current plan is the `PlanStore.plan`
  StateFlow (`content/SceneContent.kt`); `PlanStore.ask` answers a question in the background and switches every window
  to the new plan (timeline reset to 0, selection cleared; the Diorama window gets a fresh `SpatialView` via `key(plan)`).
- **Diorama** (`WindowContainer(id = "Diorama", form = Form.Volumetric)`, left of Main): `SpatialView` + ECS.
  `placementOwner (identity) -> fittedRoot (one uniform fit) -> base + objects`, built by `scene/SceneBuilder.kt`
  (meshes reused per shape+size, lit PBR materials per color with a little emissive). Built-in models (`"model": "<kind>"`,
  `scene/ModelLibrary.kt`: brigantine, rowboat, house, temple, volcano, person, cart, tree) are one root Entity at the
  object's center with an Interactable + collision box over the whole `size`, and one child Entity per part (unit
  box/sphere/cylinder scaled, rods rotated with a quaternion, custom meshes via `MeshModel` with normals/tangents/UVs/colors –
  `RawMesh` without them rendered garbage colors). `regiment` and `horseman` are sculpted (`Recipe.sculpt { … }`:
  ellipsoids, tapered tubes, boxes, X-lofts, two-sided cloth) and merged into one mesh per color with smooth per-vertex
  normals (`PartShape.Mesh.normals`, CCW outward; stretched by the inverse scale) – ~7 entities per regiment instead of ~100.
  Part colors: MAIN = plan color, DARK/LIGHT shades, fixed sail/wood/roof….
  Selection tints all parts toward gold. Boxes/spheres are placed directly; `shape: model` objects are loaded with
  `Entity.loadSuspend`, scaled to their planned footprint, stood on the base via visual bounds and given a collision box
  (code path still not exercised by an example plan). `fitIntoView` scales the whole scene to 85 % of the SpatialView. Log tag `DioramaScene`.
- **Ambience** (`scene/Ambience.kt`, `scene/SkyBuilder.kt`): optional `ambience` per moment (day, dusk, night, storm, fog,
  ash, darkness; unknown = parser error, default day). `Ambience.lookAt(moments, t)` blends the two neighbouring looks
  (pure, unit-tested). `SceneBuilder.applyAmbience` recolors its shared per-color PBR materials in place (`look.shade`:
  multiply tint, then mix toward haze) – no material creation per frame; dial and highlight use separate fixed materials.
  `SkyBuilder` adds a 6-band unlit backdrop behind the base (height follows the tallest object), a transparent unlit
  sun/moon sphere and two `ParticleComponent` emitters (rain, ash; local simulation space, rate set only on change).
  Applied from `DioramaSceneState.applyTimeline` together with object positions.
- **Main** (`DefaultWindowContainer`): title, tagline, *Show diorama* / *Show sources*, question box (`QuestionPanel`:
  SpatialUI `TextField`, *Build diorama*, suggestion `ButtonChip`s, loading/offline note), timeline, info card.
- **Questions → plans** (`plan/`): `PlanRepository.answer` POSTs `{"question"}` to the proxy (`BuildConfig.PROXY_URL`) and
  validates the reply with `ScenePlanParser`; on any error, or without a proxy, `PlanMatcher` picks the bundled plan whose
  keywords match best (`BundledPlans`, default Austerlitz). A question naming a curated tour (`BundledPlan.names`: troy, titanic,
  hannibal, apollo/moon landing, endurance/shackleton) opens that plan before the proxy is asked (`PlanMatcher.curatedMatch`,
  `PlanOrigin.CURATED`). Tours are written as small Python scripts on top of a plan builder and saved as JSON; the voices come from
  `../tools/voice/generate_voices.py` (narrator and cast per plan). Proxy code: `../proxy/` (Cloudflare Worker).
- **Figures speak** (`scene/Speech.kt`, `content/FigureVoice.kt`): optional per-object `speaker` + `speech` (array aligned
  with `moments`, null/"" = silent, ≤200 chars, not more entries than moments). `Speech.lineAt(plan, resolved, id, t)` (pure,
  unit-tested) = line at the nearest moment, null while the object is hidden. `FigureVoice` (started in `SpatialApplication`)
  derives `line` from plan + `SelectionState` + `TimelineState` and speaks it: a recorded clip
  `assets/voice/<VoiceKey.of(text)>.mp3` (first 16 hex of SHA-1 over the trimmed text) via `MediaPlayer` if bundled, else
  `android.speech.tts.TextToSpeech` (QUEUE_FLUSH; stops on null line / voice off). Clips come from
  `../tools/voice/generate_voices.py` (Chatterbox in `C:\Users\Admin\claude projekts\tools\tts-chatterbox\.venv`, one
  cloned Kokoro voice per object id in `CAST`, narrator am_onyx; skips existing clips, `--force` remakes) and are checked by
  `check_voices.py` (local Whisper, `--delete` drops mismatches). Changing a narration or line text needs a new clip
  (otherwise TTS). The emulator has no TTS engine (init -1, `FigureVoice: TextToSpeech init failed`) but plays the clips;
  logs `FigureVoice: N recorded voice clips` and `Playing clip <key> for <id> (ms)`. Bubble: `SpatialView(attachments = { AttachmentPanel("speech",
  AttachmentPanelStyle(Material.Regular, 20.dp), alignment = BOTTOM_CENTER) })`; the panel entity is a child of the
  unscaled `placementOwner` (not `fittedRoot`, so text keeps its size), placed by `DioramaSceneState.placeBubble` at the
  figure's top (visual bounds in owner space) and the scene's front edge z. InfoCard shows the quote + speaker + voice toggle.
- **Materials:** the runtime releases a local material once no entity uses it (e.g. an object's only color while it is
  highlighted); `SceneBuilder.material/fixedMaterial` recreate released (`!valid`) materials – setting a closed one crashed.
- **Sources** (`WindowContainer(id = "Sources")`, right of Main): plan title, origin, status legend, fact check (`claims`),
  numbered sources with status chips (`content/FactStatusChip.kt`: four fixed light hues + dark text, label always written).
- **Fact status** (`scene/FactStatus.kt`): sources have optional `id` and `status`, plan has optional `claims`
  (`text` ≤200, `status`, `sourceIds`); objects and moments have optional `sourceIds`. Status ids: established (default),
  disputed, theory, legend – unknown = parser error; duplicate source ids or `sourceIds` naming a missing source = error.
  `Citations` numbers sources 1..n in plan order; InfoCard and TimelinePanel append markers like "[1][3]" (`Citations.cite`).
  Keep in sync with `../proxy/src/prompt.ts`.
- **Narrator tour** (`scene/Tour.kt` pure schedule, `content/NarratorTour.kt` player): moments have optional `narration`
  (≤300 chars; missing = "title. text") and `focus` (object/group ids, validated; groups expand to members, hidden ones are
  skipped). Per moment: ease `TimelineState.position` there (`Tour.MOVE_MS` 3 s cubic ease-in-out, 33 ms frames), then
  `FigureVoice.narrate` (suspends until the clip's completion or `UtteranceProgressListener.onDone`; false without clip and
  engine / voice off / interrupted)
  while `Tour.highlightAt` cycles the focus steps (2.5 s each); without speech the stop lasts `Tour.dwellMs` (reading time
  60 ms/char, min 4 s), then a 0.6 s pause. `NarratorTour.status` (playing, moment, subtitle `narration`, `highlightIds`) drives
  the Play/Stop button + subtitle in `TimelinePanel` and the highlight in `DioramaPage` (a tapped object wins). Stop triggers:
  the position differs from the last value the tour wrote (slider, dial, SET_TIMELINE), a selection, a different plan,
  `PlanStore.ask`, Stop. Logs `NarratorTour: Stop i/n … at +ms` and `Tour finished after … ms`. Bundled tours ≈ 75 s (unit test
  keeps them in 60–90 s). Keep the narration rules in sync with `../proxy/src/prompt.ts`.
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
- `app/src/main/java/com/diorama/app/scene/ModelLibrary.kt` – built-in model kinds (pure Kotlin recipes, natural sizes, part list per kind; unit-tested bounds). Keep the kind list in sync with `../proxy/src/prompt.ts`.
- `app/src/main/java/com/diorama/app/scene/TimeDial.kt` – time dial math (angle per timeline position, twist/drag → time); the dial Entity is built in `SceneBuilder.buildDial`, its drag gesture lives in `DioramaPage`.
- `app/src/main/java/com/diorama/app/content/TimelinePanel.kt` – timeline slider; writes `TimelineState.position` (0..moments-1), snaps on release; Play/Stop tour button and narrator subtitle.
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
  spaces) and `am broadcast -a com.diorama.app.TOUR -p com.diorama.app --es action start` (or `stop`) for the narrator
  tour, and `am broadcast -a com.diorama.app.ISLAND -p com.diorama.app --es action open` (or `close`; `--ef zoom 4
  --ef yaw 90`) for the hologram island – and `LaunchActivity`.
- Hologram island: `Stage` id `Island` (`Main.kt`), content `DioramaPage(SceneMode.ISLAND)`. Stage space has its
  origin at the user's feet, -Z forward. `IslandLayout.kt` (pure, tested) owns position, zoom, height and walk-in;
  the island stands at `IslandState.spot` (default `IslandLayout.HOME`, 1.1 m ahead). `RoomWalls` (needs the runtime
  permission `com.picovr.permission.SPATIAL_DATA`, asked by `HomePage` before the Stage opens) reads VERTICAL plane
  anchors via `PlaneTrackingManager`, flattens each to a floor segment and moves the spot with
  `IslandLayout.clearSpot` when a wall is within rim + 0.15 m or between user and island. The emulator room has
  walls too. Debug: `ISLAND --ef wall_z <m> [--ef wall_half <m>]` adds a test wall ahead (`wall_z 0` clears);
  `HologramBuilder.kt` the rim, projector, light pillar, scan ring and sparks; `SceneBuilder.buildIslandTop/Rock` the
  ground disc and rock. `IslandState` (zoom, yaw, wanted/shown) is shared by gestures, main-window controls and the
  broadcast; `HomePage` opens/closes the Stage and falls back to the volumetric window.
  On the island there is no time dial (the console slider moves time); `elevation` cannot change over time,
  so units that climb a hill are a second object that becomes visible (see Austerlitz `soult_low/high`).
  Island panels (`IslandPanels.kt`): console (`IslandConsole`) and info panel (`IslandInfoPanel`) are SpatialView
  attachments under an identity `worldRoot` in Stage space, placed every frame by `IslandLayout.consolePose` /
  `infoAnchor`; `HologramBuilder.buildLeader/applyLeader` draws the line from the tapped object to the panel. The
  console glides (20 %/frame) toward `IslandState.consolePin ?: consolePose(zoom)`; its grab bar (`DragHandle`,
  `detectSpatialDragGesture` inside the panel, px → m via `LocalPhysicalLengthConverter`, y flipped) pins it with
  `IslandLayout.movedConsole` (height 0.4–2.2 m, ≥0.3 m from the user, faces the user); the pin is cleared when the
  island opens. `IslandState.consoleCollapsed` folds it to a bar (Play, date, speaker, unfold). Speaker + slider set
  `FigureVoice.enabled/volume`. Debug: `ISLAND --es console fold|unfold|home`, `--ef console_dx/dy/dz <m>`. The
  Stage minimizes the main window on open (`IslandState.mainHidden`); `HomePage` restores it **before**
  `closeStage()` – restoring fails once no Stage is open.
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

## Camera for close Diorama screenshots (emulator)
Text camera commands are unreliable; use typed plans: reset, `in-place` turn (`horizontalDegrees` -52, vertical -5),
then `move` forward ~1.8 m, backward ~1.1 m, up 0.15 m, in-place vertical -12, forward 0.3 (Diorama window then fills
the centre). Always `pico-cli camera reset -d emulator-5554` afterwards.

## Next steps
1. Deploy the proxy with a real key and try live plans (code done).
2. More model kinds / generated models (Tripo) for things the built-in library does not cover.
3. Background music for the tour (e.g. a synthesized ambient loop); camera path for a framed tour recording.
