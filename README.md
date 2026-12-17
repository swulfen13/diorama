# Diorama

A PICO Spatial SDK app (Android/Kotlin) for the PICO Emulator. Built for the **PICO Space Program** hackathon (Android track).

> 🚧 Early work in progress. This README lists only what the app does today; everything else is under *Planned*.

## What it does now
- **Scene plan:** a scene is described as JSON (format v1: title, ground color, objects with shape/size/position/rotation/color, cited sources, and timeline moments that move or hide objects and groups). The app ships two hand-written example plans: *The Mary Celeste, December 1872* ([`mary_celeste.json`](app/app/src/main/assets/scenes/mary_celeste.json)) and *Pompeii, AD 79* ([`pompeii.json`](app/app/src/main/assets/scenes/pompeii.json)) – an ordinary morning, the eruption column, pumice fall, burial and the rediscovery in 1748, with the debate about the eruption date noted in the sources. Plans are validated before use; a unit-tested parser rejects bad shapes, sizes, positions off the base and invalid colors.
- **Diorama window** (volumetric, left): builds the plan as a 3D scene with `SpatialView` + ECS – a base plate in the ground color and every object standing on it. Ships are simplified to boxes for now. The whole scene is scaled once to fit the window.
- **Ask a question:** the main window has a question field, a *Build diorama* button and suggestion chips. The question goes to a small proxy that asks Claude for a scene plan ([`proxy/`](proxy/), a Cloudflare Worker – the API key stays there, never in the APK). Without a configured proxy (the default), or if the proxy fails, the app picks the matching bundled plan by keywords and says *Offline example – connect a proxy for live scenes*. Diorama, Sources, timeline and info card all switch to the new plan.
- **Main window** (middle): title, tagline, *Show diorama* / *Show sources* buttons to reopen the other windows, and a **timeline slider**. Dragging it moves the ships smoothly between the plan's moments (departure, last log entry, found adrift, boarded, Gibraltar); objects appear or disappear halfway between moments. On release it snaps to the nearest moment and shows its date, title and text.
- **Time dial:** a brass knob on the corner of the diorama base. Pinch it and twist your wrist like a volume knob (or drag sideways) to turn time; it sweeps the whole timeline over 270° and snaps to the nearest moment on release. Dial and slider stay in sync.
- **Tap to learn more:** every part of a ship can be tapped in the Diorama window. It lights up and the main window explains it (e.g. the missing lifeboat, the last log entry). Tap it again or press *Close* to dismiss.
- **Sources window** (right): the plan's title, who wrote it, and its sources with links.

![Asking about Pompeii: the diorama shows the town under Vesuvius at 'Pumice falls on Pompeii', the Sources window lists the Pompeii sources](demo/screenshots/pompeii-eruption.png)

![Timeline at 'Found adrift' (3 / 5): the Dei Gratia has appeared next to the Mary Celeste](demo/screenshots/timeline.png)

![The Dei Gratia's hull tapped: it lights up and the main window explains it](demo/screenshots/tap-info.png)

## Planned (not built yet)
Live scene plans from Claude: the proxy code is written but not deployed yet – it needs an Anthropic API key and a Cloudflare account (see [`proxy/README.md`](proxy/README.md)); until then the app answers with its two bundled examples. Real 3D models instead of boxes, and narration.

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
