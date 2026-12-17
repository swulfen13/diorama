# Diorama

A PICO Spatial SDK app (Android/Kotlin) for the PICO Emulator. Built for the **PICO Space Program** hackathon (Android track).

> 🚧 Early work in progress. This README lists only what the app does today; everything else is under *Planned*.

## What it does now
- **Scene plan:** a scene is described as JSON (format v1: title, ground color, objects with shape/size/position/rotation/color, and cited sources). The app ships one hand-written example plan, *The Mary Celeste, December 1872* ([`mary_celeste.json`](app/app/src/main/assets/scenes/mary_celeste.json)). Plans are validated before use; a unit-tested parser rejects bad shapes, sizes, positions off the base and invalid colors.
- **Diorama window** (volumetric, left): builds the plan as a 3D scene with `SpatialView` + ECS – a base plate in the ground color and every object standing on it. Ships are simplified to boxes for now. The whole scene is scaled once to fit the window.
- **Main window** (middle): title, tagline and *Show diorama* / *Show sources* buttons to reopen the other windows.
- **Sources window** (right): the plan's title, who wrote it, and its sources with links.

![Mary Celeste scene plan: Diorama window, main window and Sources window in the PICO Emulator](demo/screenshots/scene-plan.png)

## Planned (not built yet)
Ask a question about history and Claude writes the scene plan (instead of the hand-written example). Real 3D models instead of boxes, a timeline you scrub by hand, and narration.

## Build & run
Requirements: Android SDK 35, JDK 17–21, [PICO CLI](https://developer.picoxr.com/document/pico-cli/quickstart-common/).

```bash
cd app
./gradlew assembleDebug
pico-cli emulator start --avd <your-avd>
pico-cli app install app/build/outputs/apk/debug/app-debug.apk
pico-cli app launch com.diorama.app
```

See [`app/AGENTS.md`](app/AGENTS.md) for project structure.

## License
MIT
