import { ReactNode, useState } from 'react';
import { ChevronRight, Play } from 'lucide-react';
import { Button } from '../ui/button';
import { JsonEditor } from '../json/JsonEditor';
import { PageHeader } from '../PageHeader';
import { pretty } from '../../lib/json';
import { DebuggerExample, examplesOf, OPERATION_GROUPS } from './debuggerExamples';

interface WikiPageProps {
  onTryExample: (example: DebuggerExample) => void;
}

const Code = ({ children }: { children: string }) => (
  <div className="overflow-hidden rounded-lg border bg-muted/40 px-1">
    <JsonEditor ariaLabel="Example" value={children} readOnly gutters={false} fill={false} />
  </div>
);

/**
 * A block that opens and closes. Its body is only rendered while it is open, so the page does not
 * build an editor for every example up front.
 */
function Collapsible({
  title,
  hint,
  defaultOpen = false,
  nested = false,
  children,
}: {
  title: ReactNode;
  hint?: ReactNode;
  defaultOpen?: boolean;
  nested?: boolean;
  children: ReactNode;
}) {
  const [open, setOpen] = useState(defaultOpen);
  return (
    <details
      open={open}
      onToggle={(e) => setOpen(e.currentTarget.open)}
      className={nested ? 'rounded-lg border bg-background' : 'rounded-xl border bg-card shadow-sm'}
    >
      <summary
        className={`flex cursor-pointer list-none items-baseline gap-3 select-none [&::-webkit-details-marker]:hidden ${
          nested ? 'px-3 py-2' : 'px-5 py-4'
        }`}
      >
        <ChevronRight
          className={`size-4 shrink-0 self-center text-muted-foreground transition-transform ${
            open ? 'rotate-90' : ''
          }`}
        />
        <span className={nested ? 'font-medium' : 'text-base font-semibold'}>{title}</span>
        {hint && <span className={`text-muted-foreground ${open ? '' : 'truncate'}`}>{hint}</span>}
      </summary>
      {open && (
        <div className={`space-y-4 border-t ${nested ? 'px-3 py-3' : 'px-5 py-4'}`}>{children}</div>
      )}
    </details>
  );
}

/** One example: its input, spec and result side by side, and a button to open it in the Debugger. */
function Example({
  example,
  mono,
  onTry,
}: {
  example: DebuggerExample;
  mono?: boolean;
  onTry: (example: DebuggerExample) => void;
}) {
  const result = pretty(example.expectedErrors ?? example.expected);
  return (
    <Collapsible
      nested
      title={mono ? <code>{example.title}</code> : example.title}
      hint={example.description}
    >
      <div className="grid gap-3 lg:grid-cols-[1fr_1.5fr_1fr]">
        {(
          [
            ['Input', pretty(example.input)],
            ['Spec', pretty(example.spec)],
            [example.expectedErrors ? 'Errors' : 'Output', result],
          ] as const
        ).map(([label, json]) => (
          <div key={label} className="min-w-0 space-y-1">
            <div className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
              {label}
            </div>
            <Code>{json}</Code>
          </div>
        ))}
      </div>
      <Button variant="outline" size="sm" onClick={() => onTry(example)}>
        <Play className="size-3.5" /> Open in Debugger
      </Button>
    </Collapsible>
  );
}

function Examples({
  examples,
  mono,
  onTry,
}: {
  examples: DebuggerExample[];
  mono?: boolean;
  onTry: (example: DebuggerExample) => void;
}) {
  return (
    <div className="space-y-2">
      {examples.map((example) => (
        <Example key={example.title} example={example} mono={mono} onTry={onTry} />
      ))}
    </div>
  );
}

export function WikiPage({ onTryExample: onTry }: WikiPageProps) {
  return (
    <div className="h-full overflow-y-auto">
      <PageHeader
        title="Documentation"
        description="How a spec turns one JSON document into another. Open any example to see its input, spec and output, or run it in the Debugger."
      />
      <div className="max-w-5xl space-y-3 px-6 pb-10 text-sm leading-relaxed [&_code]:rounded [&_code]:bg-muted [&_code]:px-1 [&_code]:py-0.5 [&_code]:font-mono [&_code]:text-[0.85em]">
        <Collapsible
          defaultOpen
          title="Path mappings"
          hint="Read a JSONPath from the input, write it to the output"
        >
          <p>
            A spec is a list of <code>pathMappings</code>. Each one copies the value at its{' '}
            <code>source</code> path to its <code>target</code> path, creating the objects and
            arrays the target needs. The whole spec is validated before anything runs.
          </p>
          <Code>{`{
  "pathMappings": [
    { "source": "$.order.id", "target": "$.invoice.number" },
    { "source": "$.order.customer['first name']", "target": "$.invoice.customer" }
  ]
}`}</Code>
          <p>
            Sources may use filters (<code>{'$.items[?(@.qty > 1)]'}</code>), deep scan (
            <code>$..sku</code>) and functions (<code>$.sum($.items[*].price)</code>). Keys with
            spaces or dots need bracket notation.
          </p>
          <Examples examples={examplesOf('Getting started', 'Paths')} onTry={onTry} />
        </Collapsible>

        <Collapsible title="Arrays and wildcards" hint="Indexes are kept element by element">
          <p>
            With <code>[*]</code> on both sides, every element is written at the same index, so an
            element without the field leaves a gap instead of shifting the next ones. Fewer
            wildcards in the target flatten the innermost levels; more wildcards in the target
            than in the source are rejected. The input itself may be an array. The same rules
            hold at any depth: the deep nesting examples go four levels down, with operations,
            lookups and constants on the innermost elements.
          </p>
          <Examples examples={examplesOf('Arrays and wildcards', 'Deep nesting')} onTry={onTry} />
        </Collapsible>

        <Collapsible
          title="Lookup tables and constants"
          hint="Translate codes, or write values that are not in the input"
        >
          <Code>{`{
  "lookupTables": [{ "tableName": "statuses", "tableData": { "P": "PAID" } }],
  "pathMappings": [
    { "source": "$.order.status", "target": "$.invoice.status", "lookupTable": "statuses" },
    { "target": "$.invoice.currency", "constant": "BRL" }
  ]
}`}</Code>
          <p>
            A mapping that names a table which does not exist is rejected when the spec is
            validated. A constant whose target has wildcards (<code>$.items[*].currency</code>)
            fills every element the other mappings created, at any depth: it runs after all of
            them.
          </p>
          <Examples examples={examplesOf('Constants', 'Lookup tables')} onTry={onTry} />
        </Collapsible>

        <Collapsible title="Missing values and null" hint="What is skipped and what is written">
          <p>
            A source path that matches nothing skips the mapping: the target is not written. An
            explicit <code>null</code> in the input is written as <code>null</code>; lookups and
            operations are not applied to it.
          </p>
          <Examples examples={examplesOf('Missing values and null')} onTry={onTry} />
        </Collapsible>

        <Collapsible
          title="Operations"
          hint={
            <>
              <code>operation</code> combines the source value with an operand
            </>
          }
        >
          <p>
            An operation combines the value read at <code>source</code> with an operand, then
            writes the result to <code>target</code>. The operand is a constant (
            <code>operand</code>) or the value at another path (<code>operandPath</code>); unary
            operations take none. The source comes first (<code>SUBTRACT</code> is{' '}
            <code>source - operand</code>), except in the operations named for the other order:{' '}
            <code>PREPEND</code>, <code>SUBTRACT_FROM</code> and <code>DIVIDE_INTO</code>. An
            operand path with wildcards is read at the indexes of each source element. When the operand path is
            missing, the mapping is skipped, as it is when the source is missing.
          </p>
          <p>
            Each operator works on one type, and the source and the operand must both have it:{' '}
            <code>ADD</code> on a text value fails the transformation. A source read as a list
            (deep scan, filter) is operated on element by element.
          </p>
          <div className="space-y-3">
            {OPERATION_GROUPS.map((group) => (
              <section key={group.name} className="space-y-2">
                <h3 className="font-semibold">{group.name}</h3>
                {group.description && <p className="text-muted-foreground">{group.description}</p>}
                <Examples examples={group.examples} mono onTry={onTry} />
              </section>
            ))}
          </div>
        </Collapsible>

        <Collapsible
          title="Pre- and post-processing"
          hint="Change the whole input before the mappings, or the output after them"
        >
          <p>
            <code>preProcessors</code> run in order on the input before the mappings read it, and{' '}
            <code>postProcessors</code> on the output after the mappings write it. Each step names
            a <code>processor</code> and gives it <code>args</code>:
          </p>
          <Code>{`{
  "preProcessors":  [{ "processor": "UNWRAP", "args": { "path": "$.data" } }],
  "pathMappings":   [{ "source": "$.orders[*].id", "target": "$.invoices[*].number" }],
  "postProcessors": [{ "processor": "REMOVE_NULLS" }]
}`}</Code>
          <ul className="list-disc space-y-2 pl-6">
            <li>
              <code>UNWRAP</code> (<code>path</code>): the object or list at the path becomes the
              whole document, as when an API wraps its answer in <code>data</code>.
            </li>
            <li>
              <code>REMOVE</code> (<code>paths</code>): deletes every field the paths match,
              wildcards included; a path that matches nothing is skipped.
            </li>
            <li>
              <code>REMOVE_NULLS</code>: drops the fields whose value is <code>null</code>, at any
              depth; list elements keep their places.
            </li>
          </ul>
          <p>
            The source paths read the input the pre-processors returned. In the Debugger, switch
            the input to <strong>Processed</strong> to see it; that is also where the
            highlights point. An application can add its own processors to the library.
          </p>
          <Examples examples={examplesOf('Pre- and post-processing')} onTry={onTry} />
        </Collapsible>

        <Collapsible title="Debugging and errors" hint="Try changes without saving them">
          <p>
            The Debugger runs the spec in its editor on the server, with the same engine that runs
            saved specs, and nothing is saved. Load a saved spec or one of the{' '}
            <strong>Examples</strong>, change the spec or the input, and run again.
          </p>
          <p>
            To see what a mapping does, turn on <strong>Highlight</strong> in the toolbar: with{' '}
            <strong>Hover</strong>, point at a mapping in the spec; with <strong>Click</strong>,
            click one to keep it highlighted (Esc clears it). The input values it read are marked
            in amber (dashed for the operand of an operation) and the output values it wrote in
            green.
          </p>
          <ul className="list-disc space-y-2 pl-6">
            <li>
              <strong>Invalid specification</strong>: the spec itself is wrong (unknown operator,
              missing lookup table, target with more wildcards than the source).
            </li>
            <li>
              <strong>Transformation failed</strong>: the spec is valid but cannot be applied to
              this input (for example, a division by zero).
            </li>
            <li>
              A missing target in the output usually means the source path matched nothing in the
              input.
            </li>
          </ul>
          <p>
            When the result is right, save the spec from the Editor: each save is a new version,
            and the API runs the active one at{' '}
            <code>POST /api/specification/&#123;name&#125;/transform</code>.
          </p>
          <Examples examples={examplesOf('Errors')} onTry={onTry} />
        </Collapsible>
      </div>
    </div>
  );
}
