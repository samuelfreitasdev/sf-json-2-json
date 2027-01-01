# Shortcuts for getting the project running. `make` lists them.
#
# Two ways to run it:
#   - Docker only (no JDK or Node.js needed): make up, then open http://localhost:8080
#   - Local (JDK 21+ and Docker):             make setup, make build, make run

GRADLE  := ./gradlew
COMPOSE := docker compose --profile app

.DEFAULT_GOAL := help

.PHONY: help
help: ## List the targets
	@awk 'BEGIN {FS = ":.*## "} /^##@/ {printf "\n%s\n", substr($$0, 5)} /^[a-zA-Z_-]+:.*## / {printf "  \033[36m%-12s\033[0m %s\n", $$1, $$2}' $(MAKEFILE_LIST)

##@ Docker only

.PHONY: up
up: ## Build the app image and start it with PostgreSQL (http://localhost:8080)
	$(COMPOSE) up -d --build
	@echo "Starting: http://localhost:$${APP_PORT:-8080} ('make logs' to follow it)"

.PHONY: stop
stop: ## Stop the containers; 'make up' starts them again with the same data
	$(COMPOSE) stop

.PHONY: logs
logs: ## Follow the app logs
	$(COMPOSE) logs -f app

.PHONY: image
image: ## Build the app image only (sf-json-2-json:local)
	$(COMPOSE) build app

##@ Local (JDK 21+ and Docker)

.PHONY: setup
setup: check-tools ## Download Gradle, the dependencies and Node.js, and compile everything
	$(GRADLE) assemble testClasses

.PHONY: build
build: check-tools ## Compile, test and check formatting (Testcontainers needs Docker)
	$(GRADLE) build

.PHONY: test
test: check-tools ## Run the tests
	$(GRADLE) test

.PHONY: bench
bench: check-tools ## Run the JMH benchmarks (ARGS="LargeDocument" picks some)
	$(GRADLE) :sf-benchmarks:jmh -PjmhArgs="$(ARGS)"

.PHONY: run
run: check-tools ## Run the app on :8080; PostgreSQL starts on its own
	$(GRADLE) :sf-app:bootRun

.PHONY: db
db: ## Start only PostgreSQL on :5432
	docker compose up -d db

.PHONY: format
format: ## Format the code (ktfmt through Spotless)
	$(GRADLE) spotlessApply

.PHONY: clean
clean: ## Delete the build outputs
	$(GRADLE) clean

.PHONY: check-tools
check-tools:
	@command -v java >/dev/null || { echo "Java not found: install JDK 21+, or use 'make up' (Docker only)"; exit 1; }
	@java -version 2>&1 | awk -F'"' '/version/ { split($$2, v, "."); if (v[1] < 21) { print "Java " $$2 " found, 21+ needed"; exit 1 } }'
	@command -v docker >/dev/null || { echo "Docker not found: it runs PostgreSQL and the tests"; exit 1; }
