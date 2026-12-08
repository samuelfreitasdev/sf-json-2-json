# Getting started

The quickest way to run sf-json2json (the API and the web UI) on your machine. Every command runs
from the repository root.

## 1. Get the code

```bash
git clone https://github.com/samuelfreitasdev/sf-json-2-json.git
cd sf-json-2-json
```

## 2. Run it

Pick one way.

### With Docker only (simplest)

You need [Docker](https://docs.docker.com/get-docker/) running and `make`, which macOS and
Linux include. Nothing else: Java, Gradle and Node.js stay inside the containers.

```bash
make up
```

The first run builds the app image, which takes a few minutes; later runs start in seconds.
The command returns while the app is still starting. Then open **http://localhost:8080**.

| Command               | What it does                                                    |
|-----------------------|-----------------------------------------------------------------|
| `make up`             | Builds the app if it changed and starts it with PostgreSQL     |
| `make logs`           | Follows the app's log (Ctrl+C to leave)                        |
| `make stop`           | Stops everything; the next `make up` keeps your saved specs    |
| `APP_PORT=8081 make up` | Uses another port when 8080 is taken                         |

### From the sources

To work on the code. You need **JDK 21+** and Docker (for PostgreSQL and the tests).

```bash
make setup   # checks Java and Docker, downloads the dependencies and compiles
make run     # starts PostgreSQL and the app on http://localhost:8080
```

`make build` compiles, runs the tests and checks the formatting; `make test` runs only the tests.

## 3. Try it

1. Open **http://localhost:8080** and go to the **Debugger**.
2. Pick an example from the **Examples** menu and press **Run** (or Cmd/Ctrl+Enter).
3. Change the input or the spec and watch the output change.

The REST API is documented at **http://localhost:8080/swagger-ui.html**.

## All the commands

Run `make` to list every target. If something does not start:

- **Port 8080 or 5432 is in use:** stop what is using it, or run `APP_PORT=8081 make up` for the
  app.
- **Docker is not running:** start Docker Desktop (or the Docker service) and try again.
- **The app is not answering yet:** run `make logs` and wait for `Started ApplicationKt`.

[Running and debugging](running.md) goes further: configuration, the web client's dev server,
debugging and tests.
