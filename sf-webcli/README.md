# sf-webcli

The web client of sf-json2json: a React + TypeScript app (Vite, Tailwind CSS) to list, edit, version
and debug transformation specifications against the `sf-app` API.

## Running

`./gradlew :sf-app:bootRun` builds this client and serves it at <http://localhost:8080>.

To work on the client with hot reload, keep the API running and start the Vite dev server, which
proxies `/api` to port 8080:

```bash
npm ci
npm run dev   # http://localhost:3000
```

The UI components in `src/components/ui/` come from [shadcn/ui](https://ui.shadcn.com/), used
under the MIT license in [`src/components/ui/LICENSE`](src/components/ui/LICENSE).
