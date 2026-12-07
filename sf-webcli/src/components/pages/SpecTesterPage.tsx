import { useCallback, useEffect, useRef, useState } from 'react';
import { CircleAlert, Loader2, Play, Sparkles, Workflow } from 'lucide-react';
import { toast } from 'sonner@2.0.3';
import { Spec, TransformationModel } from '../../lib/types';
import { api, ApiError } from '../../lib/api';
import { parseJson, pretty } from '../../lib/json';
import { useMediaQuery, useSessionState } from '../../lib/hooks';
import { Button } from '../ui/button';
import { Badge } from '../ui/badge';
import { Switch } from '../ui/switch';
import { Label } from '../ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../ui/select';
import { ResizableHandle, ResizablePanel, ResizablePanelGroup } from '../ui/resizable';
import { JsonPane } from '../json/JsonPane';
import { PageHeader } from '../PageHeader';

interface SpecTesterPageProps {
  specName?: string;
}

type Result =
  | { kind: 'output'; json: string; ms: number }
  | { kind: 'error'; title: string; detail: string; ms: number };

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

const DRAFT = '__draft__';
const isMac = typeof navigator !== 'undefined' && /Mac/.test(navigator.platform);

/**
 * Debugs a spec: input, spec and output side by side. The spec is an editable draft (loaded from a
 * saved one or written here), run by the library on the server without being saved.
 */
export function SpecTesterPage({ specName }: SpecTesterPageProps) {
  const [specs, setSpecs] = useState<Spec[]>([]);
  const [selected, setSelected] = useSessionState('debugger.selected', '');
  const [specJson, setSpecJson] = useSessionState('debugger.spec', '');
  const [inputJson, setInputJson] = useSessionState('debugger.input', '');
  const [autoRun, setAutoRun] = useSessionState('debugger.autoRun', true);
  const [result, setResult] = useState<Result | null>(null);
  const [ranWith, setRanWith] = useState('');
  const [running, setRunning] = useState(false);
  const wide = useMediaQuery('(min-width: 1024px)');

  const spec = specJson.trim() ? parseJson(specJson) : null;
  const input = inputJson.trim() ? parseJson(inputJson) : null;
  const ready = !!spec?.ok && !!input?.ok;
  const current = specJson + '\u0000' + inputJson;
  const stale = !!result && ranWith !== current;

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
    if (name === DRAFT) return setSelected('');
    setSelected(name);
    api
      .get(name)
      .then((summary) => {
        const active = summary.specifications.find((s) => s.isActive);
        setSpecJson(pretty(active?.specification ?? { pathMappings: [] }));
      })
      .catch((error) => toast.error(error.message));
  };

  const loadExample = () => {
    setSelected('');
    setSpecJson(pretty(EXAMPLE_SPEC));
    setInputJson(pretty(EXAMPLE_INPUT));
  };

  const run = useCallback(async () => {
    if (!spec?.ok || !input?.ok) return;
    setRunning(true);
    const started = performance.now();
    const elapsed = () => Math.round(performance.now() - started);
    try {
      const output = await api.transform(spec.value as TransformationModel, input.value);
      setResult({ kind: 'output', json: pretty(output), ms: elapsed() });
    } catch (error) {
      setResult(
        error instanceof ApiError
          ? { kind: 'error', title: error.title, detail: error.detail, ms: elapsed() }
          : { kind: 'error', title: 'Request failed', detail: String(error), ms: elapsed() },
      );
    } finally {
      setRanWith(current);
      setRunning(false);
    }
  }, [spec, input, current]);

  // Auto-run once the typing stops, whenever both sides parse.
  const runRef = useRef(run);
  runRef.current = run;
  useEffect(() => {
    if (!autoRun || !ready || ranWith === current) return;
    const timer = setTimeout(() => runRef.current(), 500);
    return () => clearTimeout(timer);
  }, [autoRun, ready, current, ranWith]);

  // Cmd/Ctrl + Enter runs from anywhere on the page.
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key === 'Enter') {
        event.preventDefault();
        runRef.current();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  return (
    <div className="flex h-full min-h-0 flex-col">
      <PageHeader
        title="Debugger"
        description="Run a draft spec on an input with the real engine. Nothing is saved."
      >
        <Select value={selected || DRAFT} onValueChange={loadSpec}>
          <SelectTrigger className="h-8 w-56" aria-label="Start from a saved spec">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={DRAFT}>Unsaved draft</SelectItem>
            {specs.map((s) => (
              <SelectItem key={s.name} value={s.name}>
                {s.name} <span className="text-muted-foreground">v{s.version}</span>
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Button variant="outline" size="sm" onClick={loadExample}>
          <Sparkles />
          Example
        </Button>
        <div className="flex items-center gap-2 px-1">
          <Switch id="auto-run" checked={autoRun} onCheckedChange={setAutoRun} />
          <Label htmlFor="auto-run" className="text-sm font-normal text-muted-foreground">
            Auto-run
          </Label>
        </div>
        <Button size="sm" onClick={run} disabled={!ready || running}>
          {running ? <Loader2 className="animate-spin" /> : <Play />}
          Run
          <kbd className="ml-1 rounded bg-primary-foreground/15 px-1.5 font-sans text-[11px]">
            {isMac ? '⌘' : 'Ctrl'} ↵
          </kbd>
        </Button>
      </PageHeader>

      <div className="min-h-0 flex-1 p-3 pt-0">
        <ResizablePanelGroup
          key={wide ? 'row' : 'column'}
          direction={wide ? 'horizontal' : 'vertical'}
          autoSaveId={wide ? 'debugger.row' : 'debugger.column'}
          className="overflow-hidden rounded-xl border bg-card shadow-sm"
        >
          <ResizablePanel defaultSize={30} minSize={15}>
            <JsonPane
              badge={<Step n={1} />}
              title="Input"
              hint="object or array"
              value={inputJson}
              onChange={setInputJson}
              placeholder='{ "a": 1 }'
            />
          </ResizablePanel>
          <ResizableHandle withHandle />
          <ResizablePanel defaultSize={36} minSize={15}>
            <JsonPane
              badge={<Step n={2} />}
              title="Spec"
              hint={selected ? `draft of ${selected}` : 'draft'}
              value={specJson}
              onChange={setSpecJson}
              placeholder='{ "pathMappings": [ { "source": "$.a", "target": "$.b" } ] }'
            />
          </ResizablePanel>
          <ResizableHandle withHandle />
          <ResizablePanel defaultSize={34} minSize={15}>
            <OutputPane result={result} running={running} stale={stale} ready={ready} />
          </ResizablePanel>
        </ResizablePanelGroup>
      </div>
    </div>
  );
}

function Step({ n }: { n: number }) {
  return (
    <span className="grid size-5 place-items-center rounded-md bg-primary/10 text-[11px] font-semibold text-primary">
      {n}
    </span>
  );
}

interface OutputPaneProps {
  result: Result | null;
  running: boolean;
  stale: boolean;
  ready: boolean;
}

function OutputPane({ result, running, stale, ready }: OutputPaneProps) {
  const badge = running ? (
    <Badge variant="secondary" className="gap-1">
      <Loader2 className="size-3 animate-spin" />
      Running
    </Badge>
  ) : stale ? (
    <Badge variant="outline" className="text-muted-foreground">
      Outdated
    </Badge>
  ) : result?.kind === 'output' ? (
    <Badge className="border-transparent bg-success/15 text-success">OK · {result.ms} ms</Badge>
  ) : result?.kind === 'error' ? (
    <Badge className="border-transparent bg-destructive/15 text-destructive">
      Failed · {result.ms} ms
    </Badge>
  ) : null;

  const status =
    result?.kind === 'error' ? (
      <span className="text-destructive">{result.title}</span>
    ) : result ? undefined : (
      <span>Waiting for a run</span>
    );

  return (
    <JsonPane
      badge={<Step n={3} />}
      title="Output"
      hint="what the library produced"
      value={result?.kind === 'output' ? result.json : ''}
      actions={badge}
      status={status}
      className={stale ? '[&_.cm-content]:opacity-60' : undefined}
    >
      {!result ? (
        <EmptyOutput ready={ready} />
      ) : result.kind === 'error' ? (
        <ErrorOutput title={result.title} detail={result.detail} />
      ) : undefined}
    </JsonPane>
  );
}

function EmptyOutput({ ready }: { ready: boolean }) {
  return (
    <div className="flex h-full flex-col items-center justify-center gap-3 p-6 text-center">
      <div className="grid size-11 place-items-center rounded-xl bg-muted text-muted-foreground">
        <Workflow className="size-5" />
      </div>
      <div className="space-y-1">
        <p className="text-sm font-medium">No output yet</p>
        <p className="max-w-60 text-xs text-muted-foreground">
          {ready
            ? `Press Run or ${isMac ? '⌘' : 'Ctrl'} + Enter to transform the input.`
            : 'Write an input and a spec, or load the example.'}
        </p>
      </div>
    </div>
  );
}

function ErrorOutput({ title, detail }: { title: string; detail: string }) {
  return (
    <div className="h-full overflow-auto p-4">
      <div className="rounded-lg border border-destructive/30 bg-destructive/5 p-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-destructive">
          <CircleAlert className="size-4" />
          {title}
        </div>
        {detail && (
          <pre className="mt-3 font-mono text-xs leading-relaxed whitespace-pre-wrap break-words text-foreground/90">
            {detail}
          </pre>
        )}
      </div>
    </div>
  );
}
