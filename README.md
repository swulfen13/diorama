# Diorama

A PICO Spatial SDK app (Android/Kotlin) for the PICO Emulator. Built for the **PICO Space Program** hackathon (Android track).

> 🚧 Early work in progress. This README lists only what the app does today; everything else is under *Planned*.

## What it does now
- Opens one planar window built with SpatialUI (`PicoTheme`) showing the app title and a tagline.
- Shows one 3D model (`box.usdz`) inside that window using `SpatialModelView`.

![Diorama window with 3D model in the PICO Emulator](demo/screenshots/first-window-model.png)

## Planned (not built yet)
Ask a question about history and get a small interactive 3D miniature scene, with a timeline, a sources panel and narration.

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
