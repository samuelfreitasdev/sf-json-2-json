# sf-webcli

Vite + React + TypeScript UI to edit and try specifications. Root conventions in
[`../CLAUDE.md`](../CLAUDE.md) apply where they fit (small PRs, changelog, PR format).

## Status

- Part of the Gradle build: `:sf-webcli:bundle` runs `npm ci` and `npm run build` with a Node.js
  the node plugin downloads (version pinned in `build.gradle.kts`), and `sf-app` copies `dist/`
  into `classpath:/static`, so `./gradlew :sf-app:bootRun` serves the UI at `http://localhost:8080`.
- Talks to `sf-app` only through `src/lib/api.ts` (`/api/specification`, `/api/transform`,
  `/api/transform/trace`, `/api/operators`); errors arrive as RFC 9457 problems (`title` + `detail`) and surface as `ApiError`.
- A spec is identified by its **name**; saving an existing one creates a new active version.
- `src/components/ui/` are shadcn/ui components (Radix primitives), copied under the MIT license
  kept in `src/components/ui/LICENSE`; `vite.config.ts` aliases their versioned imports
  (`'pkg@x.y.z'` → `'pkg'`). Add a component only when a page uses it.
- Styles are Tailwind CSS 4, compiled by `@tailwindcss/vite` from `src/index.css`, which also
  holds the light/dark color tokens (including the JSON syntax colors). Any Tailwind class works;
  the theme follows the system or the switch in the sidebar (`next-themes`, `.dark` class).
- JSON is shown and edited with `components/json/JsonEditor` (CodeMirror 6: highlighting,
  folding, inline parse errors) inside `JsonPane` (title, Format, Copy, status line). Use them
  for any JSON on screen instead of a `<textarea>` or `<pre>`.
- No tests, no linter and no type check (`vite build` strips types without checking them). The
  one exception: the examples live in JSON with the result each gives (`expected`, or
  `expectedErrors` codes), and `sf-app`'s `WebClientExamplesTest` runs them on the engine. A new
  or changed example needs its result there, or the build fails. `pages/debuggerExamples.json`
  holds the Debugger's Examples menu (the documentation shows them too, by group name) and
  `pages/operationExamples.json` one example per operator, for the documentation.

## Commands

```bash
./gradlew :sf-webcli:bundle     # production bundle in dist/ (downloads Node on first run)
npm run dev                     # dev server on :3000, proxies /api to sf-app on :8080
```

Add dependencies with the downloaded npm (`.gradle/nodejs/*/bin`) or a local one, and commit
`package-lock.json`: the build runs `npm ci`.

## Layout

- `src/components/pages/` – `SpecsListPage`, `SpecEditorPage`, `SpecTesterPage` (the Debugger:
  input, spec and output in resizable panes; runs the draft through `/api/transform` without
  saving it, on Run, Cmd/Ctrl+Enter or auto-run), `WikiPage` (spec reference).
  `MappingHighlight` holds the Debugger's highlight mode: while it is on, runs use the trace, and
  the mapping under the mouse (or clicked) highlights what it read and wrote; it is picked from
  the spec, from `MappingsList` (one row per mapping, with its read and write counts) or from the
  output (the mapping that wrote the value).
  `PerformancePanel` (with `RunsChart`, a plain SVG chart: no chart library) shows how long the
  runs take, from the `Timing` that `api.transform`/`api.trace` measure: round trip and body
  sizes on the client, the engine's time from the `Server-Timing` header.
  `CollapsiblePane` holds the pane controls: the input, spec and output panes collapse to a strip
  (collapsible `Panel`s, kept in the saved layout), and the optional panes close from their header.
  `ExpectedPane` compares the output with an expected one through `lib/jsonDiff.ts`, which reports
  differences as normalized JsonPaths so the editors mark them like the trace's.
- `components/json/highlight.ts` – maps normalized JsonPaths (`$['a'][0]`, the trace's notation)
  to text ranges through the CodeMirror JSON syntax tree, and marks them; `JsonEditor` takes
  `highlights` and reports the path under the mouse with `onPointerPath`.
- `src/components/spec/SpecBuilder` – the Editor's form view of a spec: one row per mapping,
  operators from `GET /api/operators`. It edits the same `MappingSpec` as the JSON view and writes
  it back pretty-printed; `lib/mappingForm.ts` keeps a mapping it touched free of unused fields
  and reads typed values (`10`, `true`, `"10"`).
- `src/components/` – `Layout` (sidebar, theme switch), `PageHeader`, `json/` (editor and pane).
- `App.tsx` loads the Editor, Debugger and Documentation pages with `React.lazy`, so the first load
  (the Specs list) carries neither CodeMirror nor the examples. Keep the Specs list free of static
  imports of them; import them dynamically where it needs them.
- `src/components/ui/` – shadcn/ui primitives; prefer reusing them over writing new ones.
- `src/lib/` – `types.ts` (mirrors the API and the spec model), `api.ts` (the only API client),
  `json.ts`, `hooks.ts`, `time.ts`, `format.ts` (small helpers), `specInputs.ts` (the input the
  Debugger fills in for a saved spec: the last one written for it, kept in `localStorage`, or
  the input of the example of the same name; examples are saved under `exampleSpecName`).
- Chart colors: `--chart-emphasis` (the series that matters) and `--chart-context` (gray) in
  `index.css`, a pair checked for contrast and color-blind separation in both themes.
