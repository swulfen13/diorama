# Diorama

A spatial app for PICO that turns questions into interactive 3D scenes you can explore.

Built for the **PICO Space Program** hackathon (Android track, PICO Spatial SDK).

> 🚧 Work in progress.

## Current state
A PICO Spatial SDK (6.3.4) app with one window and one 3D model, running in the PICO Emulator.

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
