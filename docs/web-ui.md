# Web UI

**Spec Studio** is a React client for writing, versioning and debugging specs. `sf-app` serves it
at `http://localhost:8080` (see [Running and debugging](running.md)). Every run goes through the
real engine, so what works there works in the library.

The theme follows the system or the switch at the bottom of the sidebar, which can also be
collapsed.

## Specs

![Specs list](images/specs.png)

Saved specs, newest version of each, with their mapping and lookup counts.

- **Search** filters by name.
- **New spec** opens an empty spec in the Editor.
- **Add examples** saves the Debugger's [examples](#debugger) as specs named after them
  (`invoice-from-an-order`), with their descriptions. Names already taken are left alone, and the
  example of an invalid spec is skipped, as the API refuses it. An empty list offers it too.
- **Debug** opens the spec in the Debugger, with an input to run it on: the input last written
  for that spec in this browser, or else the input of the example it was saved from.
  **Edit** opens it in the Editor.
- The **⋯** menu duplicates or deletes a spec (deleting removes every version and asks first).

## Editor

![Editor showing the invoice spec in the form: one row per mapping, with its path or value, target, operation and lookup](images/editor.png)

In motion: the invoice spec opened from the list. A new mapping gets a source, a target and a
`PREPEND` operation with its operand, and the JSON view shows it with only the fields it uses.

![Editor in motion: searching the specs, opening the invoice spec, adding a mapping with an operation in the form, then the same spec in the JSON view](images/spec-editor.gif)

- **Form | JSON** switches how the spec is edited; both edit the same spec, and the choice is
  kept for the session.
  - The **form** shows one row per mapping: where the value comes from (**Path** or a fixed
    **Value**), the target path, the operation and the lookup. An operator that takes an operand
    asks for it, as a value or a path; the operators listed are the ones the engine knows
    (`GET /api/operators`). Each row can move up or down, be duplicated or be removed, and **Add
    mapping** adds one. A value reads as a number, `true`, `false` or `null` when it is one;
    quote it (`"10"`) to keep it text.
  - Lookup tables and processors are edited in the JSON view for now; the form keeps them as
    they are. While the JSON does not parse, the form asks you to fix it there.
- The JSON editor highlights syntax, folds blocks and marks parse errors inline; **Format** and
  **Copy** sit in the pane header.
- **Details** holds the name (fixed once saved) and the description, with the mapping and lookup
  counts.
- **Save version** (`⌘S` / `Ctrl+S`) validates the spec and saves it as a new version, which
  becomes the active one. An invalid spec is refused with the list of problems.
- **Versions** lists every version, newest first; click one to load it.
- **Debug** opens the spec being edited in the Debugger.

## Debugger

![Debugger](images/debugger.png)

Input, spec and output side by side, in resizable panes. Nothing is saved: it is a place to try
a draft.

The button at the right of each pane header collapses the pane to a strip; click the strip to
expand it again. The sizes and the collapsed panes are kept. The optional panes (Expected,
Mappings and Performance) have a close button instead, and their toggle opens them again.

- **Start from a saved spec** with the selector, or from one of the **Examples**: one or two
  ready-made input and spec pairs per topic (getting started, paths, arrays and wildcards, deep
  nesting, constants, lookups, missing values and `null`, text, numbers, boolean, dates,
  pre- and post-processing, and errors), on realistic documents, each a working case of what the
  [spec reference](spec-reference.md) and [operations](operations.md) describe. The deep nesting
  ones go four levels of lists down.
- **Run** (`⌘↵` / `Ctrl+Enter`), or turn on **Auto-run** to run as you type. The output header
  shows the status and the time; a failure shows the error instead of the output: each problem
  of an invalid spec with its code and the mapping it is in (`Mapping #2`, counted from 0, as in
  the trace), or the mapping that failed on the input. Those mappings are marked in red in the
  spec until it changes.
- **Expected** splits the output pane to compare the output with the one you expect: paste it,
  or take the current output with **Use output**. The badge says whether they match or how many
  values differ; differing values are marked with a dashed red border on both sides (changed,
  missing from the output, or not expected). Key order does not count. An example fills in its
  expected output.
- **Highlight** shows what a mapping touched: in **Hover** mode, point at a mapping in the spec;
  in **Click** mode, click it to pin it. The values it read are marked in the input (operands with
  a dashed border), the values it wrote are marked in the output, and the badge in the spec header
  sums it up (`#10 3 values + 3 operands → 3 positions`). It works the other way too: point at
  (or click) a value in the output to light up the mapping that wrote it. The screenshot shows the `MULTIPLY`
  mapping of the **Invoice from an order** example: each price times its quantity.
- **Mappings** (the list button in the spec header) lists the spec's mappings, one row each
  (`$.order.id → $.invoice.number`, with its operator or lookup), with what each read and wrote
  in the last run (`3 → 3`). A mapping that wrote nothing is flagged: its source matched nothing
  in this input. Pointing at (or clicking) a row highlights that mapping, as in the spec.
- **Processed** input: when the spec has `preProcessors`, the input header offers **Original**
  and **Processed**. The processed view is read-only and shows the input as the pre-processors
  left it: what the mappings read, so the highlights are marked there.
- **Performance** (on by default; the header toggle hides it) shows how long the runs take. Each
  run splits its round trip into the engine's own time, which the server reports in a
  `Server-Timing` header, and the rest: the network and the reading and writing of JSON. The tiles
  give the median, p95 and minimum over the runs of the current spec and input, and the response
  and request sizes; the chart stacks both parts for the last 40 runs, earlier specs or inputs
  faded, with each run's figures on hover. **Run 20×** runs the same spec and input 20 times in a
  row for steadier figures. **Pin as baseline** keeps the current medians: after changing the spec
  or the input, each tile shows how its median compares (`−43%`, in green when it is more than
  5% faster, red when slower), and the chart draws the baseline's engine time as a dashed line. The first runs after the app starts are slower, while the JVM warms up.

  ![Debugger with the Unwrap an API envelope example: the processed input, without the envelope, with the names a mapping read highlighted](images/debugger-preprocessing.png)

In motion, tracing: the saved **invoice-from-an-order** spec opens with its input. With **Hover**
on, each mapping lights up what it read and wrote; the **Mappings** list counts both. With
**Click**, a value in the output pins the mapping that wrote it, and changing a quantity in the
input updates its total as you type. Then the **Unwrap an API envelope** example, with the input
shown as the pre-processors left it.

![Debugger tracing: hovering mappings, the mappings list, clicking output values to pin the mapping that wrote them, editing a quantity, then the pre-processing example](images/debugger-trace.gif)

In motion, checking: the **Invoice from an order** example with **Expected** on matches, a
changed quantity shows the difference, and **Use output** accepts it. A wrong operator fails
with the mapping it is in marked. **Run 20×** fills the Performance chart, **Pin as baseline**
keeps those medians, and the next run shows its change against them. Last, Expected closes from
its header and the input pane collapses and expands.

![Debugger checking: the expected output matching then differing, an error blamed on its mapping, twenty runs pinned as a baseline and compared, then closing and collapsing panes](images/debugger-check.gif)

![Debugger, dark theme](images/debugger-dark.png)

## Documentation

![Documentation](images/documentation.png)

A reference of the spec format inside the app, in sections that open and close: mappings,
arrays, lookups and constants, missing values, operations, and debugging and errors. Each section
lists its examples (the Debugger's, by topic), and Operations has one example per operator, grouped
by type. An example opens to show its input, spec and output side by side, and **Open in
Debugger** loads it there to change and run. The examples are run on the engine by the build, so
the output shown is the one the engine gives.
