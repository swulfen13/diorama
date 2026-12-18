# Diorama

A PICO Spatial SDK app (Android/Kotlin) for the PICO Emulator. Built for the **PICO Space Program** hackathon (Android track).

> 🚧 Early work in progress. This README lists only what the app does today; everything else is under *Planned*.

## What it does now
- **Scene plan:** a scene is described as JSON (format v1: title, ground color, objects with shape or built-in model/size/position/rotation/color, cited sources, and timeline moments that move or hide objects and groups). The app ships three hand-written example plans. It opens with *Austerlitz, 2 December 1805* ([`austerlitz.json`](app/app/src/main/assets/scenes/austerlitz.json)) – Napoleon's "Battle of the Three Emperors" in six moments: the trap of the evening before, the Allied columns marching into the fog, the "sun of Austerlitz" as Soult's divisions storm the Pratzen Heights, the clash of the two Guards' cavalry, the retreat over the frozen Satschan ponds and Napoleon's proclamation the next day. 33 things can be tapped: divisions, the Russian and French Guards, guns, the heights, villages, the ponds, Napoleon, Kutuzov, Tsar Alexander, General Rapp and two ordinary soldiers who speak; the fact check marks the drowning numbers as disputed and the thousands sunk under the ice as a legend. The other two are *The Mary Celeste, December 1872* ([`mary_celeste.json`](app/app/src/main/assets/scenes/mary_celeste.json)) and *Pompeii, AD 79* ([`pompeii.json`](app/app/src/main/assets/scenes/pompeii.json)) – an ordinary morning, the eruption column, pumice fall, burial and the rediscovery in 1748, with the debate about the eruption date noted in the sources. Plans are validated before use; a unit-tested parser rejects bad shapes, unknown model kinds, sizes, positions off the base and invalid colors.
- **Hologram island** (opens at start): the diorama floats freely in your room, in Full Space (a `Stage` in `Mixed` style, so you still see the real room). The scene stands on a piece of land with an irregular shore and an earth wall, a jagged rock and drifting stones underneath, a softly flickering cyan rim, and a projector on the floor that sends a pillar of light up to the rock with a scan ring and rising sparks. It floats at table height straight in front of you, just before the main window, and bobs gently. **Walk around it** to see it from every side, **drag** it to turn it, **pinch with both hands** to make it bigger or smaller. Make it big enough (or press *Walk in*) and it lands on the floor around you – you stand inside the scene between the armies. While the island is open the main window steps aside (it is minimized) and a large **glass console** floats just in front of the island's rim, a little below its ground and leaning back like a lectern: the current moment's date and title in large type (the narrator's words while the tour plays), a round *Play* button, the timeline slider and five small icons – *Smaller*, *Bigger*, *Walk in* / *Float again*, *Main window* (show or hide it) and *Leave hologram*. Turning is done by dragging the island itself; on the island the slider replaces the brass time dial. When the island grows around you, the console stays just ahead of you. **Tap an object** on the island and a translucent info panel opens beside the island, joined to the object by a thin glowing line: what it is, what the sources say about it (with source markers), and the figure's imagined line if it speaks. Tap the object again, the bare ground or the × to close it.

  ![Austerlitz on the island with the console](demo/screenshots/austerlitz-island.png)
  ![Close-up: Napoleon tapped on Žuráň hill, speech bubble and info panel, Soult's divisions on the Pratzen Heights](demo/screenshots/austerlitz-closeup.png)
  ![Info panel with leader line](demo/screenshots/island-info.png)
  ![Hologram island, side view](demo/screenshots/island-side.png)
  ![Walked into the island](demo/screenshots/island-walkin.png)
- **Diorama window** (volumetric): the same scene fitted into a window, for when you leave the hologram (or if the Stage cannot open). It builds the plan as a 3D scene with `SpatialView` + ECS – a base plate in the ground color and every object standing on it. The whole scene is scaled once to fit the window.
- **Model library:** plans can say `"model": "brigantine"` instead of a box. Thirteen built-in low-poly miniatures are built in code from simple parts and custom meshes, no 3D files or cloud service needed: `brigantine` (two-masted ship with tapered hull, masts, square sails, gaff sail and jibs), `rowboat`, `house`, `temple` (podium, steps, columns, pediment), `volcano` (with glowing crater), `person`, `cart`, `tree`, and for battles `regiment` (15 soldiers in three ranks with muskets and a flag), `horseman`, `cannon`, `hill` (with a plateau to stand on) and `pond`. Each is stretched to the planned size, tinted with the plan's color and lit with soft shading. The Mary Celeste and the Dei Gratia are now real ships with a lifeboat and crew on deck; Pompeii has Vesuvius, the Temple of Jupiter, houses, people, a cart and trees. Claude's proxy prompt lists the kinds, so live plans can use them too.
- **Ask a question:** the main window has a question field, a *Build diorama* button and suggestion chips. The question goes to a small proxy that asks Claude for a scene plan ([`proxy/`](proxy/), a Cloudflare Worker – the API key stays there, never in the APK). Without a configured proxy (the default), or if the proxy fails, the app picks the matching bundled plan by keywords and says *Offline example – connect a proxy for live scenes*. Diorama, Sources, timeline and info card all switch to the new plan.
- **Main window** (middle): title, tagline, *Enter / Leave hologram*, *Show diorama* / *Show sources* buttons, and a **timeline slider**. Dragging it moves the ships smoothly between the plan's moments (departure, last log entry, found adrift, boarded, Gibraltar); objects appear or disappear halfway between moments. On release it snaps to the nearest moment and shows its date, title and text.
- **Time dial:** a brass knob on the corner of the diorama base. Pinch it and twist your wrist like a volume knob (or drag sideways) to turn time; it sweeps the whole timeline over 270° and snaps to the nearest moment on release. Dial and slider stay in sync.
- **Light and weather change with time:** every moment can set a mood – `day`, `dusk`, `night`, `storm`, `fog`, `ash` or `darkness`. Turning the slider or dial blends smoothly between neighbouring moments: a sky backdrop behind the base fades through its colors, the sun (or moon) moves across it, all model colors and the ground are darkened or tinted, rain falls in a storm and ash drifts down over Pompeii. Pompeii goes from a sunny morning through the ash fall to the darkness of the next morning and back to daylight in 1748; the Mary Celeste's last log entry is shown at dusk. The mood is atmosphere, not a weather record, and the plans say so.
- **Tap to learn more:** every object can be tapped in the Diorama window – a whole ship, its lifeboat, a person, a house. It lights up (models are tinted gold) and the main window explains it (e.g. the missing lifeboat, the last log entry). Tap it again or press *Close* to dismiss.
- **Figures speak:** tap a person and they answer in the first person about the current moment – a frosted speech bubble floats above them in the Diorama window, and the main window shows the quote with the speaker's name, marked *imagined voice, based on the sources*. The line follows the timeline; people who have vanished or are not there yet stay silent. On a device with a speech engine the line is also read aloud with Android's built-in text-to-speech (local, no network, *Voice on/off* button); without one (as on the emulator) it is text only. In the Mary Celeste, Captain Briggs and a sailor speak until the ship is found empty, then Captain David Morehouse of the Dei Gratia and his first mate Oliver Deveau, who boarded her and sailed her to Gibraltar. In Pompeii a baker, a shopkeeper and a carter talk through the eruption and an excavator speaks in 1748. Claude's proxy prompt asks for these lines too, with facts only from the sources.
- **Narrator tour:** press *Play tour* next to the timeline and the diorama plays itself, no hands needed. For each moment the timeline glides there (a smooth 3-second ease – ships sail, the sky changes), a narrator line appears as a subtitle and is read aloud by the local text-to-speech voice (on the emulator, without a voice, each line stays up for its reading time), and the objects it talks about light up gold one after another. Both bundled tours last about 75 seconds and end at the last moment; the narration only states what the sources support and uses the fact-check wording ("one theory is …"). Moving the slider or dial, tapping an object, asking a new question or pressing *Stop tour* hands control back at once. Claude's proxy prompt asks for a narration and focus objects for every moment, and the parser checks their length and ids.
- **Sources window** (right): the plan's title, who wrote it, and a **fact check** that makes visible what is known and what is not. A short legend explains four colored status chips, each with its name written on it: *Established* (documented and accepted), *Disputed* (sources disagree), *Theory* (an explanation, not proven) and *Legend* (a myth told as fact). Below it, key statements carry their chip and source markers, then the numbered sources with their status and links. The Mary Celeste lists the established facts, the popular theories (fear of the alcohol cargo, a faulty sounding), the disputed suspicion of foul play from the Gibraltar salvage hearing, and the legend of the half-eaten breakfast spread by fiction such as Arthur Conan Doyle's 1884 story; Pompeii marks the eruption date as disputed and the cause of death in the surges as a theory. Object explanations and moment texts in the main window end in the same markers, e.g. *[2][3]*, so every statement points to a source. Claude's proxy prompt asks for statuses, claims and source links too, and the parser rejects unknown statuses or links to missing sources.

![Pompeii at 'The eruption column': Vesuvius erupts behind the Temple of Jupiter, the forum, houses, trees and townspeople](demo/screenshots/models-pompeii.png)

![Pompeii in three moods: an ordinary morning, pumice and ash falling under a brown sky, and the darkness of the next morning](demo/screenshots/ambience-pompeii.png)

![The Mary Celeste at her last log entry, shown at dusk: violet-to-orange sky and a low sun](demo/screenshots/ambience-mary-celeste-dusk.png)

![Timeline at 'Found adrift' (3 / 5): the Mary Celeste, her lifeboat and crew gone, with the Dei Gratia arriving behind her](demo/screenshots/models-mary-celeste.png)

![The Mary Celeste tapped: the whole ship lights up gold](demo/screenshots/models-selected.png)

![Oliver Deveau, first mate of the Dei Gratia, speaks at 'Boarded – nobody aboard': a speech bubble above the Mary Celeste](demo/screenshots/figures-speak.png)

![A shopkeeper at the Pompeii forum speaks at 'The eruption column'](demo/screenshots/figures-speak-pompeii.png)

![Narrator tour at 'Boarded – nobody aboard' (4 / 5): the subtitle reads the narration, the slider glides on its own and the Mary Celeste lights up in the diorama](demo/screenshots/tour-3.png)

![Fact check in the Sources window: a legend of the four statuses, then established facts, two theories, a disputed accusation and a legend about the Mary Celeste, each with source markers](demo/screenshots/fact-status-sources.png)

![The three windows: the lifeboat's explanation and the moment text end in source markers like [2][3] that match the numbered sources on the right](demo/screenshots/fact-status.png)

## Planned (not built yet)
Live scene plans from Claude: the proxy code is written but not deployed yet – it needs an Anthropic API key and a Cloudflare account (see [`proxy/README.md`](proxy/README.md)); until then the app answers with its three bundled examples. Detailed generated 3D models (e.g. Tripo) for things the built-in library does not cover. Background music for the narrator tour. Distinct voices per figure (all figures use the device's default voice).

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
