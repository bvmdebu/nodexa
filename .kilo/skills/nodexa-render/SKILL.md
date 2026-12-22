---
name: nodexa-render
description: Render live Nodexa UI screenshots headlessly - wasm dev server, URL deep-links to every screen, Playwright capture with pixel verification.
---

# Rendering Nodexa UI Screenshots (headless)

The app compiles to WebAssembly, so any screen can be rendered without a device.

## 1. Start the preview server

```bash
cd /home/debabratamondal/Projects/Nodexa/nodexa-global/nodexa
source ~/tools/env.sh
./gradlew :composeApp:wasmJsBrowserDevelopmentRun --console=plain
```

Serves `http://localhost:8080`. Restart it after ANY Kotlin source change (no hot reload for Kotlin).

## 2. URL deep-links

`composeApp/src/wasmJsMain/.../MainWasm.kt` maps the URL hash to the initial screen; `?theme=dark` forces dark:

- `#contacts`, `#add`, `#requests`, `#groups`, `#hub`, `#archive`, `#blocked`, `#profile`, `#settings`, `#backup`, `#about`, `#bootstrap`, `#onboarding`, `#lock`

Demo data and demo-id routes (`#chat`, `#group`, `#call`, `#incoming`, `#conference`) were removed; the app starts empty.

`document.title` becomes `nodexa-<route>` - use it to verify which screen actually booted.

## 3. Capture with Playwright

Playwright 1.65.2 + chromium are installed under `~/.var/app/com.vscodium.codium/cache/ms-playwright/` and `/tmp/kilo/node_modules/playwright`. The integrated browser tool requires system Chrome (unavailable); drive headless chromium directly:

```js
const { chromium } = require('playwright');   // run from /tmp/kilo
const browser = await chromium.launch({ headless: true,
  args: ['--no-sandbox', '--disable-gpu', '--enable-unsafe-swiftshader', '--use-angle=swiftshader'] });
const page = await browser.newPage({ viewport: { width: 420, height: 900 } });
await page.goto('http://localhost:8080/?theme=dark#chat', { waitUntil: 'load' });
await page.waitForTimeout(12000);             // wasm needs ~8-14s to render
await page.screenshot({ path: 'out.png' });
```

Batch screenshots take >120s - run them as 2-3 bash calls or raise the timeout.

## 4. Verify captures (never trust file size alone)

Identical byte sizes across different screens = a stale bundle. Check pixel content with pngjs (installed in /tmp/kilo): unique colors, non-background pixel %, and bounding box. Background of the glass theme is `#070B14` with teal/violet/blue glow orbs.

Output convention: `nodexa-global/nodexa/docs/screenshots/<NN>-<screen>.png`.
