import { useEffect, useState } from 'react';
import { Spec } from '../../lib/types';
import { api, ApiError } from '../../lib/api';
import { Button } from '../ui/button';
import { Label } from '../ui/label';
import { Textarea } from '../ui/textarea';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../ui/card';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../ui/select';
import { Alert, AlertDescription, AlertTitle } from '../ui/alert';
import { Play, AlertCircle, CheckCircle, Copy } from 'lucide-react';
import { toast } from 'sonner@2.0.3';

interface SpecTesterPageProps {
  specName?: string;
}

type Result =
  | { kind: 'output'; json: string }
  | { kind: 'error'; title: string; detail: string };

// The example from the README: a lookup, a constant, a concatenation and a per-item product.
const EXAMPLE_SPEC = {
  lookupTables: [{ tableName: 'statuses', tableData: { P: 'PAID' } }],
  pathMappings: [
    { source: '$.order.id', target: '$.invoice.number' },
    { source: '$.order.status', target: '$.invoice.status', lookupTable: 'statuses' },
    { target: '$.invoice.currency', additionalTransform: { constantSourceValue: 'BRL' } },
    {
      source: '$.order.customer.first',
      target: '$.invoice.greeting',
      additionalTransform: { operator: 'LHS_STRING_CONCAT', constantSourceValue: 'Dear ' },
    },
    { source: '$.order.items[*].sku', target: '$.invoice.lines[*].sku' },
    {
      source: '$.order.items[*].price',
      target: '$.invoice.lines[*].total',
      additionalTransform: { operator: 'MUL', sourcePath: '$.order.items[*].qty' },
    },
  ],
};

const EXAMPLE_INPUT = {
  order: {
    id: 'ORD-1',
    status: 'P',
    customer: { first: 'Ana' },
    items: [
      { sku: 'A-1', price: 30.0, qty: 2 },
      { sku: 'B-2', price: 100.0, qty: 1 },
    ],
  },
};

const pretty = (value: unknown) => JSON.stringify(value, null, 2);

/** Parses a JSON text, or returns the parser's message. */
function parse(text: string): { value?: unknown; error?: string } {
  try {
    return { value: JSON.parse(text) };
  } catch (error) {
    return { error: error instanceof Error ? error.message : 'Invalid JSON' };
  }
}

/**
 * Debugs a spec: the spec is an editable draft (loaded from a saved one or written here), run by
 * the library on the server without being saved, so every change can be tried at once.
 */
export function SpecTesterPage({ specName }: SpecTesterPageProps) {
  const [specs, setSpecs] = useState<Spec[]>([]);
  const [selected, setSelected] = useState(specName ?? '');
  const [specJson, setSpecJson] = useState('');
  const [inputJson, setInputJson] = useState('');
  const [result, setResult] = useState<Result | null>(null);
  const [running, setRunning] = useState(false);

  const specError = specJson.trim() ? parse(specJson).error : undefined;
  const inputError = inputJson.trim() ? parse(inputJson).error : undefined;

  useEffect(() => {
    api
      .list()
      .then((page) => setSpecs(page.content))
      .catch((error) => toast.error(`Could not load specs: ${error.message}`));
  }, []);

  useEffect(() => {
    if (specName) loadSpec(specName);
  }, [specName]);

  const loadSpec = (name: string) => {
    setSelected(name);
    api
      .get(name)
      .then((summary) => {
        const active = summary.specifications.find((s) => s.isActive);
        setSpecJson(pretty(active?.specification ?? { pathMappings: [] }));
        setResult(null);
      })
      .catch((error) => toast.error(error.message));
  };

  const loadExample = () => {
    setSelected('');
    setSpecJson(pretty(EXAMPLE_SPEC));
    setInputJson(pretty(EXAMPLE_INPUT));
    setResult(null);
  };

  const run = async () => {
    setRunning(true);
    try {
      const output = await api.transform(JSON.parse(specJson), JSON.parse(inputJson));
      setResult({ kind: 'output', json: pretty(output) });
    } catch (error) {
      setResult(
        error instanceof ApiError
          ? { kind: 'error', title: error.title, detail: error.detail }
          : { kind: 'error', title: 'Request failed', detail: String(error) },
      );
    } finally {
      setRunning(false);
    }
  };

  const copyOutput = () => {
    if (result?.kind === 'output') {
      navigator.clipboard.writeText(result.json);
      toast.success('Output copied to clipboard');
    }
  };

  const canRun = specJson.trim() && inputJson.trim() && !specError && !inputError && !running;

  return (
    <div className="p-6 max-w-[1600px] mx-auto">
      <div className="mb-6 flex items-end gap-2">
        <div className="flex-1">
          <Label htmlFor="spec-select">Start from a saved spec</Label>
          <Select value={selected} onValueChange={loadSpec}>
            <SelectTrigger id="spec-select">
              <SelectValue placeholder="Select a spec, or write one below" />
            </SelectTrigger>
            <SelectContent>
              {specs.map((spec) => (
                <SelectItem key={spec.name} value={spec.name}>
                  {spec.name} (v{spec.version})
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <Button variant="outline" onClick={loadExample}>
          Load Example
        </Button>
        <Button onClick={run} disabled={!canRun}>
          <Play className="w-4 h-4 mr-2" />
          {running ? 'Running…' : 'Run'}
        </Button>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        <JsonCard
          title="Spec"
          description="Draft run as is; changes here are not saved"
          value={specJson}
          onChange={setSpecJson}
          error={specError}
          placeholder='{ "pathMappings": [ { "source": "$.a", "target": "$.b" } ] }'
        />
        <JsonCard
          title="Input"
          description="JSON object or array to transform"
          value={inputJson}
          onChange={setInputJson}
          error={inputError}
          placeholder='{ "a": 1 }'
        />

        <Card>
          <CardHeader>
            <div className="flex items-center justify-between">
              <div>
                <CardTitle>Output</CardTitle>
                <CardDescription>What the library produced</CardDescription>
              </div>
              {result?.kind === 'output' && (
                <Button variant="outline" size="sm" onClick={copyOutput}>
                  <Copy className="w-4 h-4 mr-2" />
                  Copy
                </Button>
              )}
            </div>
          </CardHeader>
          <CardContent>
            {!result && (
              <div className="flex items-center justify-center h-[480px] text-muted-foreground">
                Run the spec to see the result
              </div>
            )}
            {result?.kind === 'error' && (
              <Alert variant="destructive">
                <AlertCircle className="h-4 w-4" />
                <AlertTitle>{result.title}</AlertTitle>
                <AlertDescription className="whitespace-pre-wrap break-words">
                  {result.detail}
                </AlertDescription>
              </Alert>
            )}
            {result?.kind === 'output' && (
              <div className="space-y-4">
                <Alert>
                  <CheckCircle className="h-4 w-4" />
                  <AlertDescription>Transformation successful</AlertDescription>
                </Alert>
                <Textarea value={result.json} readOnly rows={20} className="font-mono" />
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}

interface JsonCardProps {
  title: string;
  description: string;
  value: string;
  onChange: (value: string) => void;
  error?: string;
  placeholder: string;
}

function JsonCard({ title, description, value, onChange, error, placeholder }: JsonCardProps) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent>
        <Textarea
          aria-label={title}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          rows={24}
          className="font-mono"
        />
        {error && (
          <Alert variant="destructive" className="mt-4">
            <AlertCircle className="h-4 w-4" />
            <AlertDescription>{error}</AlertDescription>
          </Alert>
        )}
      </CardContent>
    </Card>
  );
}
