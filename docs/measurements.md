# Measurements and checks

The figures behind the claims about speed, numbers and behaviour, how each one was obtained and
how to get it again.

They were taken on 2026-12-25 at commit `86cd973`, on an Apple M1 Pro (8 cores, 16 GB), macOS
27.3.1, Temurin JDK 21.0.13. Times depend on the machine and on what else it is doing: compare
ratios from your own run, not the milliseconds.

All commands run from the repository root. They need JDK 21+ and, for `bench`, the full git
history.

```bash
docs/measurements/reproduce.sh tests    # the tests of the library
docs/measurements/reproduce.sh claims   # lists, constants, numbers, null, errors
docs/measurements/reproduce.sh bench    # the speed-ups, before and after
docs/measurements/reproduce.sh memory   # the heap a transformation needs
docs/measurements/reproduce.sh tools    # the JOLT and JSLT snippets (downloads from Maven Central)
docs/measurements/reproduce.sh candidates  # the costs behind improvements.md
```

## Tests

`tests` ran 284 tests in `sf-core` and `sf-json-transformer`, with no failure. It does not include
the tests of the service and the repository, which need Docker.

## Speed-ups

`bench` clones the repository into a temporary folder and builds four commits: each speed-up and
the one right before it. [`Bench.java`](measurements/Bench.java) transforms each document 60 times
to warm up, then takes the median of 41 timed runs. The four versions run twice, one after the
other. This is a plain timing loop, not a JMH benchmark, and only `transform` of an input already
parsed is timed.

- `large-deep`: 50 orders of 20 items of 5 parts, two mappings with three wildcards each.
- `small-N`: two items with N fields, N mappings with one wildcard each.

Median milliseconds, first and second round:

| Document   | Before `1f6dfad` | `1f6dfad`     | Before `2fb537e` | `2fb537e`     |
|------------|------------------|---------------|------------------|---------------|
| large-deep | 149.0 / 143.3    | 52.5 / 48.1   | 50.4 / 48.5      | 6.51 / 6.67   |
| small-10   | 0.303 / 0.290    | 0.189 / 0.215 | 0.198 / 0.230    | 0.119 / 0.107 |
| small-40   | 1.111 / 0.848    | 0.677 / 0.622 | 0.537 / 0.713    | 0.478 / 0.465 |
| small-150  | 1.808 / 1.994    | 1.965 / 1.716 | 1.674 / 2.079    | 1.249 / 1.224 |
| small-300  | 3.567 / 3.609    | 2.965 / 2.911 | 2.806 / 2.917    | 1.962 / 2.052 |
| small-600  | 7.230 / 7.172    | 4.649 / 4.697 | 4.574 / 4.660    | 2.519 / 2.558 |

What they support:

- `1f6dfad` (values written straight into the output,
  [#70](https://github.com/samuelfreitasdev/sf-json-2-json/pull/70)): 2.8 to 3.0 times faster on
  the large document, as the changelog's "about 3 times".
- `2fb537e` (wildcard paths no longer compiled for each element,
  [#73](https://github.com/samuelfreitasdev/sf-json-2-json/pull/73)): 7.3 to 7.7 times faster on
  the large document, as the changelog's "about 7 times".
- For `2fb537e` on small documents, the changelog says 2.5 times. These documents gave 1.1 to 2.1
  times. The changelog's document is not recorded, so this neither confirms nor refutes it.

Parallel runs, which `1f6dfad` also aimed at, were not measured.

## JMH benchmarks

The `sf-benchmarks` module runs the documents of `Bench.java` and `Candidates.java` with
[JMH](https://github.com/openjdk/jmh), which gives steadier figures than those timing loops:

```bash
./gradlew :sf-benchmarks:jmh                                   # all of them, about 2 minutes
./gradlew :sf-benchmarks:jmh -PjmhArgs="LargeDocument"         # the ones matching a name
make bench ARGS="ManyMappings -p fields=600"                   # with any JMH option
```

CI compiles them but does not run them: timings on shared runners vary too much to fail a pull
request on. To check a change, run them on the same idle machine before and after it.

## Memory

`memory` was run on 2027-01-01 at commit `ca9fe8b`, on the same machine, once per size.
[`Memory.java`](measurements/Memory.java) transforms a list of orders, with five list-to-list
mappings, from JSON text to the output's bytes. The script looks for the smallest heap (`-Xmx`)
that finishes, to within 10%.

| Input  | Smallest heap | Heap / input |
|--------|---------------|--------------|
| 1 MB   | 21 MB         | 21           |
| 10 MB  | 147 MB        | 15           |
| 50 MB  | 686 MB        | 14           |
| 100 MB | 1356 MB       | 14           |
| 200 MB | 2697 MB       | 13           |

These are figures for this document and this spec. Nested lists and the service, which also holds
the request and the response, were not measured.

## Numbers

From `claims`, with the input passed as JSON text:

| Input                            | Copied as                        |
|----------------------------------|----------------------------------|
| `1234567.89`                     | `1234567.89`                     |
| `12345678901234567.89`           | `1.2345678901234568E16`          |
| `1.00000000000000000001`         | `1.0`                            |
| `123456789012345678901234567890` | `123456789012345678901234567890` |
| `1e400`                          | `Infinity`                       |

Decimals in JSON text are read as `Double`, and `ADD` on `1e400` then fails:
[#109](https://github.com/samuelfreitasdev/sf-json-2-json/issues/109). Large integers keep every
digit. A `Map` input holding a `BigDecimal` was also copied exactly, in a check that is not part
of the script.

## Behaviour

`claims` prints each case with its label. It shows that wildcards keep indexes and gaps, that fewer
target wildcards flatten, that a constant listed first still fills the list, that `0.1 + 0.2` is
`0.3`, that `null` is written while a missing field is skipped, that two invalid mappings are
reported together, and that a misspelled field is refused on its own, before the other errors.

## Other tools

`tools` runs JOLT 0.1.8 and JSLT 0.2.0 ([`OtherTools.java`](measurements/OtherTools.java)) on a cut
of the README's example:

```text
JOLT: {"invoice":{"lines":[{"sku":"A-1"},{"sku":"B-2"}]}}
JSLT: {"number":"ORD-1"}
```

It only shows that the two snippets work. No speed or feature comparison was measured.

## Spec Studio

These were checked by hand. Start a copy with its own database and port, so a development database
is left alone:

```bash
docker compose -p json2json-check -f compose.yaml -f docs/measurements/compose.isolated.yaml --profile app up -d --build
```

Open `http://localhost:18080`, then:

1. **Add examples** on the Specs page (28 specs were saved), and **Debug** one.
2. Open **Performance**, choose **Run 20×**, then **Pin as baseline**.
3. Open **Expected** and choose **Use output**.
4. Set tracing to **Click** and click a number in the output: the values it came from are
   highlighted in the input, and its mapping in the spec.

Over the [REST API](rest-api.md), saving a spec and then an update gave version 2 as the current
one. No request sent credentials, and all were answered: the service has no authentication.

Remove the copy and its data with:

```bash
docker compose -p json2json-check -f compose.yaml -f docs/measurements/compose.isolated.yaml --profile app down -v
docker rmi json2json-check-app:local
```
