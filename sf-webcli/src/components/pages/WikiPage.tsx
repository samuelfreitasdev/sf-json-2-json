import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../ui/card';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '../ui/tabs';
import { JsonEditor } from '../json/JsonEditor';
import { PageHeader } from '../PageHeader';

const Code = ({ children }: { children: string }) => (
  <div className="overflow-hidden rounded-lg border bg-muted/40 px-1">
    <JsonEditor ariaLabel="Example" value={children} readOnly gutters={false} fill={false} />
  </div>
);

const OPERATIONS: [string, string][] = [
  ['Text', 'LHS_STRING_CONCAT, RHS_STRING_CONCAT'],
  ['Numbers', 'ADD, MUL, LHS_SUB, RHS_SUB, LHS_DIV, RHS_DIV'],
  ['Boolean', 'AND, OR, XOR, NOT'],
  ['Dates', 'TO_EPOCHMILLIS (ISO-8601 text → epoch ms), TO_ISO8601'],
];

export function WikiPage() {
  return (
    <div className="h-full overflow-y-auto">
      <PageHeader
        title="Documentation"
        description="How a spec turns one JSON document into another"
      />
      <div className="max-w-4xl px-6 pb-10 text-sm leading-relaxed [&_code]:rounded [&_code]:bg-muted [&_code]:px-1 [&_code]:py-0.5 [&_code]:font-mono [&_code]:text-[0.85em]">
      <Tabs defaultValue="mappings" className="space-y-6">
        <TabsList className="flex-wrap">
          <TabsTrigger value="mappings">Path Mappings</TabsTrigger>
          <TabsTrigger value="wildcards">Arrays</TabsTrigger>
          <TabsTrigger value="lookups">Lookups &amp; Constants</TabsTrigger>
          <TabsTrigger value="operations">Operations</TabsTrigger>
          <TabsTrigger value="debugging">Debugging</TabsTrigger>
        </TabsList>

        <TabsContent value="mappings">
          <Card>
            <CardHeader>
              <CardTitle>Path mappings</CardTitle>
              <CardDescription>Read a JSONPath from the input, write it to the output</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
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
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="wildcards">
          <Card>
            <CardHeader>
              <CardTitle>Arrays and wildcards</CardTitle>
              <CardDescription>Indexes are kept element by element</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <p>
                With <code>[*]</code> on both sides, every element is written at the same index, so an
                element without the field leaves a gap instead of shifting the next ones. Fewer
                wildcards in the target flatten the innermost levels; more wildcards in the target
                than in the source are rejected.
              </p>
              <Code>{`{ "source": "$.orders[*].items[*].sku", "target": "$.lines[*].skus[*]" }
{ "source": "$.orders[*].items[*].sku", "target": "$.allSkus[*]" }`}</Code>
              <p>The input itself may be an array:</p>
              <Code>{`{ "source": "$[*].name", "target": "$.names[*]" }`}</Code>
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="lookups">
          <Card>
            <CardHeader>
              <CardTitle>Lookup tables and constants</CardTitle>
              <CardDescription>Translate codes, or write values that are not in the input</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <Code>{`{
  "lookupTables": [{ "tableName": "statuses", "tableData": { "P": "PAID" } }],
  "pathMappings": [
    { "source": "$.order.status", "target": "$.invoice.status", "lookupTable": "statuses" },
    { "target": "$.invoice.currency", "additionalTransform": { "constantSourceValue": "BRL" } }
  ]
}`}</Code>
              <p>
                A mapping that names a table which does not exist is rejected when the spec is
                validated.
              </p>
              <p>
                A constant whose target has wildcards (<code>$.items[*].currency</code>) fills every
                element the other mappings created, at any depth: it runs after all of them.
              </p>
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="operations">
          <Card>
            <CardHeader>
              <CardTitle>Operations</CardTitle>
              <CardDescription>
                <code>additionalTransform</code> combines the source value with an operand
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <table className="w-full text-left">
                <tbody>
                  {OPERATIONS.map(([kind, operators]) => (
                    <tr key={kind} className="border-b border-border">
                      <td className="py-2 pr-4">{kind}</td>
                      <td className="py-2 font-mono">{operators}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <p>
                <code>RHS_</code> puts the operand on the right of the source value (
                <code>source - operand</code>), <code>LHS_</code> on the left (
                <code>operand - source</code>). The operand is a constant (
                <code>constantSourceValue</code>) or another path (<code>sourcePath</code>); a path
                with wildcards is read at the indexes of each source element.
              </p>
              <Code>{`{
  "source": "$.order.items[*].price",
  "target": "$.invoice.lines[*].total",
  "additionalTransform": { "operator": "MUL", "sourcePath": "$.order.items[*].qty" }
}`}</Code>
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="debugging">
          <Card>
            <CardHeader>
              <CardTitle>Debugging a spec</CardTitle>
              <CardDescription>Try changes without saving them</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <p>
                The Debugger runs the spec in its editor on the server, with the same engine that
                runs saved specs, and nothing is saved. Load a saved spec or one of the{' '}
                <strong>Examples</strong> (one or two per topic: paths, wildcards, constants, lookups,
                missing values, each family of operations and errors), change the spec or the input,
                and run again.
              </p>
              <p>
                To see what a mapping does, turn on <strong>Highlight</strong> in the toolbar:
                with <strong>Hover</strong>, point at a mapping in the spec; with{' '}
                <strong>Click</strong>, click one to keep it highlighted (Esc clears it). The input
                values it read are marked in amber (dashed for the operand of an operation) and the
                output values it wrote in green.
              </p>
              <ul className="list-disc pl-6 space-y-2">
                <li>
                  <strong>Invalid specification</strong>: the spec itself is wrong (unknown
                  operator, missing lookup table, target with more wildcards than the source).
                </li>
                <li>
                  <strong>Transformation failed</strong>: the spec is valid but cannot be applied to
                  this input (for example, a division by zero).
                </li>
                <li>
                  A missing target in the output usually means the source path matched nothing in
                  the input.
                </li>
              </ul>
              <p>
                When the result is right, save the spec from the Editor: each save is a new version,
                and the API runs the active one at{' '}
                <code>POST /api/specification/&#123;name&#125;/transform</code>.
              </p>
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>
      </div>
    </div>
  );
}
