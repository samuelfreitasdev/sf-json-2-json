# sf-webcli

Vite + React + TypeScript UI to edit and try specifications. Root conventions in
[`../CLAUDE.md`](../CLAUDE.md) apply where they fit (small PRs, changelog, PR format).

## Status

- Part of the Gradle build: `:sf-webcli:bundle` runs `npm ci` and `npm run build` with a Node.js
  the node plugin downloads (version pinned in `build.gradle.kts`), and `sf-app` copies `dist/`
  into `classpath:/static`, so `./gradlew :sf-app:bootRun` serves the UI at `http://localhost:8080`.
- Talks to `sf-app` only through `src/lib/api.ts` (`/api/specification`, `/api/transform`); errors
  arrive as RFC 9457 problems (`title` + `detail`) and surface as `ApiError`.
- A spec is identified by its **name**; saving an existing one creates a new active version.
- Generated from a Figma bundle (see `README.md`): `src/components/ui/` are shadcn/Radix
  primitives, and `vite.config.ts` aliases versioned imports (`'pkg@x.y.z'` → `'pkg'`).
- No tests, no linter and no type check (`vite build` strips types without checking them).

## Commands

```bash
./gradlew :sf-webcli:bundle     # production bundle in dist/ (downloads Node on first run)
npm run dev                     # dev server on :3000, proxies /api to sf-app on :8080
```

Add dependencies with the downloaded npm (`.gradle/nodejs/*/bin`) or a local one, and commit
`package-lock.json`: the build runs `npm ci`.

## Layout

- `src/components/pages/` – `SpecsListPage`, `SpecEditorPage`, `SpecTesterPage` (the Debugger:
  runs a draft spec through `/api/transform` without saving it), `WikiPage` (spec reference).
- `src/components/ui/` – generated UI primitives; prefer reusing them over writing new ones.
- `src/lib/` – `types.ts` (mirrors the API and the spec model), `api.ts` (the only API client).
- `src/guidelines/Guidelines.md` – design guidelines from the Figma bundle.
