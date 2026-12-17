# Diorama proxy (Cloudflare Worker)

Turns a history question into a Diorama scene plan (format v1) with Claude. The Anthropic API key is stored
as a Worker secret, so it never ends up in the APK or in this repository.

```
App  --POST {"question": "..."}-->  Worker  --Messages API-->  Claude
App  <--------- scene plan JSON ---------  Worker
```

- `src/index.ts` – request handling, Claude call (streaming, refusal fallback), JSON extraction.
- `src/prompt.ts` – system prompt that describes scene plan format v1 exactly (keep in sync with
  `app/app/src/main/java/com/diorama/app/scene/ScenePlan.kt`).
- `wrangler.toml` – model (`MODEL`, default `claude-fable-5-2`; `claude-opus-5-5` is cheaper and faster) and `EFFORT`.

The app validates every plan again and falls back to its bundled example plans if the proxy is unreachable,
slow (3 min timeout) or returns an invalid plan.

## Deploy

You need a Cloudflare account and an Anthropic API key (console.anthropic.com).

```bash
cd proxy
npm install
npx wrangler login                          # opens the browser
npx wrangler secret put ANTHROPIC_API_KEY   # paste the key when asked; it is stored encrypted at Cloudflare
npx wrangler deploy                         # prints the URL, e.g. https://diorama-proxy.<you>.workers.dev
```

Test it:

```bash
curl -X POST https://diorama-proxy.<you>.workers.dev -H "content-type: application/json" \
  -d '{"question": "The sinking of the Titanic"}'
```

## Connect the app

Add the URL to `app/local.properties` (this file is not committed):

```properties
diorama.proxyUrl=https://diorama-proxy.<you>.workers.dev
```

Rebuild and install the app (`./gradlew assembleDebug`). Questions are now answered live; the main window
shows "Scene written live by Claude". Without the line the app stays in offline mode.

## Local development

Put `ANTHROPIC_API_KEY=...` into `proxy/.dev.vars` (ignored by git) and run `npx wrangler dev`.
The emulator reaches your PC at `http://10.0.2.2:8787`, but Android blocks plain HTTP by default,
so use the deployed HTTPS URL for the app.

## Cost and abuse

Anyone who knows the Worker URL can use it, and every question costs tokens on your key. Questions are
limited to 300 characters. Set a spending limit in the Anthropic Console, and delete the Worker
(`npx wrangler delete`) or rotate the key after the hackathon.
