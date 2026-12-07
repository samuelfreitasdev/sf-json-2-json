# sf-webcli

Vite + React + TypeScript UI to edit and try specifications. Root conventions in
[`../CLAUDE.md`](../CLAUDE.md) apply where they fit (small PRs, changelog, PR format).

## Status

- Not part of the Gradle build (`include("sf-webcli")` is commented out in
  `settings.gradle.kts`); its `build.gradle.kts` only wraps npm tasks.
- Generated from a Figma bundle (see `README.md`): `src/components/ui/` are shadcn/Radix
  primitives, and `vite.config.ts` aliases versioned imports (`'pkg@x.y.z'` → `'pkg'`).
- Does **not** talk to `sf-app` yet: specs are kept in `localStorage` (`src/lib/storage.ts`), and
  `src/lib/transformer.ts` is a browser-side stand-in, not the Kotlin engine.
- No tests and no linter.

## Commands

```bash
npm install
npm run dev     # dev server
npm run build   # production bundle in dist/
```

## Layout

- `src/components/pages/` – `SpecsListPage`, `SpecEditorPage`, `SpecTesterPage`, `WikiPage`.
- `src/components/ui/` – generated UI primitives; prefer reusing them over writing new ones.
- `src/lib/` – `types.ts`, `storage.ts`, `transformer.ts`.
- `src/guidelines/Guidelines.md` – design guidelines from the Figma bundle.
