# Diorama

A PICO Spatial SDK app (Android/Kotlin) for the PICO Emulator. Built for the **PICO Space Program** hackathon (Android track).

> 🚧 Early work in progress. This README lists only what the app does today; everything else is under *Planned*.

## What it does now
- Opens a main window built with SpatialUI (`PicoTheme`) with the app title, a tagline and buttons to open the other windows.
- Opens a volumetric **Diorama** window to the left of the main window. It is a 3D scene built with `SpatialView` + ECS: a base plate generated in code, with one 3D model (`box.usdz`) standing on it. The whole scene is scaled once to fit the window.
- Opens a second window, **Sources**, to the right of the main window. It lists every object in the scene and where it comes from (currently the base plate and the sample model). *Show diorama* and *Show sources* reopen the windows after they were closed.

![Diorama window, main window and Sources window in the PICO Emulator](demo/screenshots/three-windows.png)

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
