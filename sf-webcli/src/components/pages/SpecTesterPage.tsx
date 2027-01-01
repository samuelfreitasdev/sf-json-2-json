import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ChevronDown,
  CircleAlert,
  Gauge,
  ListChecks,
  ListTree,
  Loader2,
  Play,
  Sparkles,
  Workflow,
} from 'lucide-react';
import { toast } from 'sonner@2.0.3';
import { Hinted } from '../Hinted';
import { MappingTrace, Spec, MappingSpec, TracedTransformation } from '../../lib/types';
import { api, ApiError, SpecProblem } from '../../lib/api';
import { parseJson, pretty } from '../../lib/json';
import { useMediaQuery, useSessionState } from '../../lib/hooks';
import { inputFor, rememberInput } from '../../lib/specInputs';
import { jsonDiff } from '../../lib/jsonDiff';
import { ExpectedPane, marks } from './ExpectedPane';
import { ToggleGroup, ToggleGroupItem } from '../ui/toggle-group';
import { Button } from '../ui/button';
import { Badge } from '../ui/badge';
import { Switch } from '../ui/switch';
import { Toggle } from '../ui/toggle';
import { Label } from '../ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../ui/select';
import { useDefaultLayout } from 'react-resizable-panels';
import { ResizableHandle, ResizablePanel, ResizablePanelGroup } from '../ui/resizable';
import {
  COLLAPSED_SIZE,
  CollapseButton,
  CollapsedPane,
  useCollapsiblePanel,
} from './CollapsiblePane';
import { JsonPane } from '../json/JsonPane';
import { PageHeader } from '../PageHeader';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSub,
  DropdownMenuSubContent,
  DropdownMenuSubTrigger,
  DropdownMenuTrigger,
} from '../ui/dropdown-menu';
import { DebuggerExample, EXAMPLE_GROUPS } from './debuggerExamples';
import type { PathHighlight } from '../json/highlight';
import {
  HighlightMode,
  HighlightModeToggle,
  HighlightSummary,
  useMappingHighlight,
} from './MappingHighlight';
import { MappingsList } from './MappingsList';
import {
  BENCHMARK_RUNS,
  KEPT_RUNS,
  PerformancePanel,
  RunSample,
  runKey,
} from './PerformancePanel';

interface SpecTesterPageProps {
  specName?: string;
  /** An example to load on arrival, as the documentation's "Open in Debugger" does. */
  example?: DebuggerExample;
}

type Result =
  | { kind: 'output'; json: string; ms: number; trace?: MappingTrace[]; processed?: string }
  | {
      kind: 'error';
      title: string;
      detail: string;
      ms: number;
      /** The problems of an invalid spec, and the mappings at fault. */
      problems: SpecProblem[];
      mappings: number[];
    };

const DRAFT = '__draft__';
const isMac = typeof navigator !== 'undefined' && /Mac/.test(navigator.platform);

/**
 * Debugs a spec: input, spec and output side by side. The spec is an editable draft (loaded from a
 * saved one or written here), run by the library on the server without being saved.
 */
export function SpecTesterPage({ specName, example }: SpecTesterPageProps) {
  const [specs, setSpecs] = useState<Spec[]>([]);
  const [selected, setSelected] = useSessionState('debugger.selected', '');
  const [specJson, setSpecJson] = useSessionState('debugger.spec', '');
  const [inputJson, setInputJson] = useSessionState('debugger.input', '');
  const [expectedJson, setExpectedJson] = useSessionState('debugger.expected', '');
  const [showExpected, setShowExpected] = useSessionState('debugger.showExpected', false);
  const [autoRun, setAutoRun] = useSessionState('debugger.autoRun', true);
  // Engine and response options, on by default: turn one off to compare in Performance.
  const [directPaths, setDirectPaths] = useSessionState('debugger.directPaths', true);
  const [compact, setCompact] = useSessionState('debugger.compact', true);
  const [mode, setMode] = useSessionState<HighlightMode>('debugger.highlight', 'off');
  const [inputView, setInputView] = useSessionState<InputView>('debugger.inputView', 'original');
  const [result, setResult] = useState<Result | null>(null);
  const [ranWith, setRanWith] = useState('');
  const [running, setRunning] = useState(false);
  const [showMappings, setShowMappings] = useSessionState('debugger.showMappings', false);
  const [showPerformance, setShowPerformance] = useSessionState('debugger.performance', true);
  const [samples, setSamples] = useState<RunSample[]>([]);
  const [runCount, setRunCount] = useState(0);
  const [benchmark, setBenchmark] = useState<{ done: number; total: number } | null>(null);
  const wide = useMediaQuery('(min-width: 1024px)');
  // Pane sizes are kept per orientation, across visits.
  const layout = useDefaultLayout({ id: wide ? 'debugger.row' : 'debugger.column' });
  const inputPanel = useCollapsiblePanel();
  const specPanel = useCollapsiblePanel();
  const outputPanel = useCollapsiblePanel();
  const collapsible = (panel: ReturnType<typeof useCollapsiblePanel>) => ({
    collapsible: true,
    collapsedSize: COLLAPSED_SIZE,
    panelRef: panel.panelRef,
    onResize: panel.onResize,
  });

  const spec = specJson.trim() ? parseJson(specJson) : null;
  const input = inputJson.trim() ? parseJson(inputJson) : null;
  const ready = !!spec?.ok && !!input?.ok;
  const current = specJson + '\u0000' + inputJson + '\u0000' + directPaths + compact;
  const stale = !!result && ranWith !== current;
  const trace = result?.kind === 'output' && !stale ? (result.trace ?? null) : null;
  const highlight = useMappingHighlight(mode, trace);
  // The mappings a failed run blames are marked in the spec until it changes.
  const blamed = result?.kind === 'error' && !stale ? result.mappings : [];
  const specHighlights = blamed.length
    ? blamed.map((index) => ({ path: `$['mappings'][${index}]`, kind: 'error' as const }))
    : highlight.spec;
  // The input the pre-processors returned: what the mappings read and the highlights point into.
  const processed = result?.kind === 'output' && !stale ? result.processed : undefined;
  const showProcessed = inputView === 'processed' && processed !== undefined;
  // The current output against the expected one, once both are there.
  const output = result?.kind === 'output' && !stale ? result.json : null;
  const expected = expectedJson.trim() ? parseJson(expectedJson) : null;
  const differences = useMemo(
    () =>
      showExpected && output !== null && expected?.ok
        ? jsonDiff(JSON.parse(output), expected.value)
        : null,
    [showExpected, output, expectedJson],
  );

  useEffect(() => {
    api
      .list()
      .then((page) => setSpecs(page.content))
      .catch((error) => toast.error(`Could not load specs: ${error.message}`));
  }, []);

  useEffect(() => {
    if (specName) loadSpec(specName);
  }, [specName]);

  useEffect(() => {
    if (example) loadExample(example);
  }, [example]);

  const loadSpec = (name: string) => {
    if (name === DRAFT) return setSelected('');
    setSelected(name);
    api
      .get(name)
      .then((summary) => {
        const active = summary.specifications.find((s) => s.isActive);
        setSpecJson(pretty(active?.specification ?? { mappings: [] }));
        // A saved spec comes with something to run it on, when there is one.
        const saved = inputFor(name);
        if (saved !== undefined) setInputJson(saved);
      })
      .catch((error) => toast.error(error.message));
  };

  const editInput = (text: string) => {
    setInputJson(text);
    if (selected) rememberInput(selected, text);
  };

  const loadExample = (example: DebuggerExample) => {
    setSelected('');
    setSpecJson(pretty(example.spec));
    setInputJson(pretty(example.input));
    setExpectedJson(example.expected === undefined ? '' : pretty(example.expected));
  };

  /** Runs the spec on the input and shows the output; false when it failed. */
  const run = useCallback(async () => {
    if (!spec?.ok || !input?.ok) return false;
    setRunning(true);
    const started = performance.now();
    const elapsed = () => Math.round(performance.now() - started);
    try {
      // Tracing costs a little more, so it only runs while highlighting is on, or to show what
      // the pre-processors made of the input.
      const model = spec.value as MappingSpec;
      const wantsTrace = mode !== 'off' || showMappings;
      const traced = wantsTrace || (model.preProcessors?.length ?? 0) > 0;
      const { value, timing } = traced
        ? await api.trace(model, input.value, directPaths, compact)
        : await api.transform(model, input.value, directPaths, compact);
      const { output, trace, input: read } = traced
        ? (value as TracedTransformation)
        : { output: value, trace: undefined, input: undefined };
      setResult({
        kind: 'output',
        json: pretty(output),
        ms: Math.round(timing.roundTripMs),
        trace: wantsTrace ? trace : undefined,
        processed: read == null ? undefined : pretty(read),
      });
      setSamples((kept) => [...kept, { key: runKey(current), traced, timing }].slice(-KEPT_RUNS));
      setRunCount((count) => count + 1);
      return true;
    } catch (error) {
      setResult(
        error instanceof ApiError
          ? {
              kind: 'error',
              title: error.title,
              detail: error.detail,
              ms: elapsed(),
              problems: error.errors,
              mappings: error.mappings,
            }
          : {
              kind: 'error',
              title: 'Request failed',
              detail: String(error),
              ms: elapsed(),
              problems: [],
              mappings: [],
            },
      );
      return false;
    } finally {
      setRanWith(current);
      setRunning(false);
    }
  }, [spec, input, current, mode, showMappings, directPaths, compact]);

  /** Runs the same spec and input several times in a row, for steadier statistics. */
  const runRepeatedly = async () => {
    setBenchmark({ done: 0, total: BENCHMARK_RUNS });
    try {
      for (let done = 1; done <= BENCHMARK_RUNS; done++) {
        if (!(await run())) break;
        setBenchmark({ done, total: BENCHMARK_RUNS });
      }
    } finally {
      setBenchmark(null);
    }
  };

  // Auto-run once the typing stops, whenever both sides parse.
  const runRef = useRef(run);
  runRef.current = run;
  useEffect(() => {
    if (!autoRun || !ready || ranWith === current) return;
    const timer = setTimeout(() => runRef.current(), 500);
    return () => clearTimeout(timer);
  }, [autoRun, ready, current, ranWith]);

  // Turning highlighting on traces the current output once, without waiting for an edit.
  const needsTrace =
    (mode !== 'off' || showMappings) && result?.kind === 'output' && !stale && !result.trace;
  useEffect(() => {
    if (needsTrace && !running) runRef.current();
  }, [needsTrace, running]);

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
          <SelectTrigger className="h-8 w-56" aria-label="Start from a saved spec"
            title="Start from a saved spec, or keep your unsaved draft"
          >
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
        <Hinted hint="Load an example spec with an input to run it on">
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button variant="outline" size="sm">
                <Sparkles />
                Examples
                <ChevronDown className="opacity-60" />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              {EXAMPLE_GROUPS.map((group) => (
                <DropdownMenuSub key={group.name}>
                  <DropdownMenuSubTrigger>{group.name}</DropdownMenuSubTrigger>
                  <DropdownMenuSubContent className="w-72">
                    {group.examples.map((example) => (
                      <DropdownMenuItem
                        key={example.title}
                        className="flex-col items-start gap-0.5"
                        onSelect={() => loadExample(example)}
                      >
                        <span>{example.title}</span>
                        <span className="text-xs text-muted-foreground">{example.description}</span>
                      </DropdownMenuItem>
                    ))}
                  </DropdownMenuSubContent>
                </DropdownMenuSub>
              ))}
            </DropdownMenuContent>
          </DropdownMenu>
        </Hinted>
        <HighlightModeToggle mode={mode} onChange={setMode} />
        <Hinted hint="Compare the output with an expected one and mark the differences">
          <Toggle
            variant="outline"
            size="sm"
            pressed={showExpected}
            onPressedChange={setShowExpected}
            aria-label="Compare the output with the expected one"
            className="px-2.5 text-xs"
          >
            <ListChecks />
            Expected
          </Toggle>
        </Hinted>
        <Hinted hint="Show how long the runs take, and compare them with a pinned baseline">
          <Toggle
            variant="outline"
            size="sm"
            pressed={showPerformance}
            onPressedChange={setShowPerformance}
            aria-label="Show how long the runs take"
            className="px-2.5 text-xs"
          >
            <Gauge />
            Performance
          </Toggle>
        </Hinted>
        <Hinted hint="On, the engine walks the input for simple wildcard paths instead of asking JsonPath for them. Same output, less memory and time">
          <div className="flex items-center gap-2 px-1">
            <Switch id="direct-paths" checked={directPaths} onCheckedChange={setDirectPaths} />
            <Label htmlFor="direct-paths" className="text-sm font-normal text-muted-foreground">
              Direct paths
            </Label>
          </div>
        </Hinted>
        <Hinted hint="On, the response has no indentation, so it is smaller and quicker to send. The output pane looks the same either way">
          <div className="flex items-center gap-2 px-1">
            <Switch id="compact" checked={compact} onCheckedChange={setCompact} />
            <Label htmlFor="compact" className="text-sm font-normal text-muted-foreground">
              Compact response
            </Label>
          </div>
        </Hinted>
        <Hinted hint="Run again by itself shortly after you stop editing the input or the spec">
          <div className="flex items-center gap-2 px-1">
            <Switch id="auto-run" checked={autoRun} onCheckedChange={setAutoRun} />
            <Label htmlFor="auto-run" className="text-sm font-normal text-muted-foreground">
              Auto-run
            </Label>
          </div>
        </Hinted>
        <Hinted hint="Run the spec on the input; nothing is saved">
          <Button
            size="sm"
            onClick={() => run()}
            disabled={!ready || running}
          >
            {running ? <Loader2 className="animate-spin" /> : <Play />}
            Run
            <kbd className="ml-1 rounded bg-primary-foreground/15 px-1.5 font-sans text-[11px]">
              {isMac ? '⌘' : 'Ctrl'} ↵
            </kbd>
          </Button>
        </Hinted>
      </PageHeader>

      <div className="flex min-h-0 flex-1 flex-col gap-3 p-3 pt-0">
        <ResizablePanelGroup
          key={wide ? 'row' : 'column'}
          orientation={wide ? 'horizontal' : 'vertical'}
          {...layout}
          className="min-h-0 flex-1 overflow-hidden rounded-xl border bg-card shadow-sm"
        >
          <ResizablePanel defaultSize="30%" id="input" minSize="15%" {...collapsible(inputPanel)}>
            {inputPanel.collapsed ? (
              <CollapsedPane
                title="Input"
                badge={<Step n={1} />}
                across={wide}
                onExpand={inputPanel.expand}
              />
            ) : (
              <JsonPane
                badge={<Step n={1} />}
                title="Input"
                // The view toggle takes the hint's place when there is a processed input.
                hint={processed === undefined ? 'object or array' : undefined}
                value={showProcessed ? processed : inputJson}
                onChange={showProcessed ? undefined : editInput}
                placeholder='{ "a": 1 }'
                actions={
                  processed !== undefined && <InputViewToggle view={inputView} onChange={setInputView} />
                }
                // With pre-processors, the mappings read the processed input, so only it is marked.
                highlights={processed === undefined || showProcessed ? highlight.input : []}
                trailing={<CollapseButton title="Input" onClick={inputPanel.collapse} />}
              />
            )}
          </ResizablePanel>
          <ResizableHandle withHandle />
          <ResizablePanel defaultSize="36%" id="spec" minSize="15%" {...collapsible(specPanel)}>
            {specPanel.collapsed ? (
              <CollapsedPane
                title="Spec"
                badge={<Step n={2} />}
                across={wide}
                onExpand={specPanel.expand}
              />
            ) : (
              <ResizablePanelGroup orientation="vertical">
                <ResizablePanel id="spec-editor" minSize="25%">
                  <JsonPane
                    badge={<Step n={2} />}
                    title="Spec"
                    hint={selected ? `draft of ${selected}` : 'draft'}
                    value={specJson}
                    onChange={setSpecJson}
                    placeholder='{ "mappings": [ { "source": "$.a", "target": "$.b" } ] }'
                    actions={
                      <>
                        <HighlightSummary highlight={highlight} traced={!!trace} />
                        <Toggle
                          size="sm"
                          pressed={showMappings}
                          onPressedChange={setShowMappings}
                          aria-label="List the mappings with what each read and wrote"
                          title="Mappings"
                          className="h-7 min-w-7 px-1.5"
                        >
                          <ListTree />
                        </Toggle>
                      </>
                    }
                    highlights={specHighlights}
                    onPointerPath={mode === 'off' ? undefined : highlight.onSpecPointer}
                    trailing={<CollapseButton title="Spec" onClick={specPanel.collapse} />}
                  />
                </ResizablePanel>
                {showMappings && (
                  <>
                    <ResizableHandle withHandle />
                    <ResizablePanel defaultSize="40%" id="spec-mappings" minSize="15%">
                      <MappingsList
                        mappings={spec?.ok ? ((spec.value as MappingSpec).mappings ?? []) : []}
                        trace={trace}
                        highlight={highlight}
                        onClose={() => setShowMappings(false)}
                      />
                    </ResizablePanel>
                  </>
                )}
              </ResizablePanelGroup>
            )}
          </ResizablePanel>
          <ResizableHandle withHandle />
          <ResizablePanel defaultSize="34%" id="output" minSize="15%" {...collapsible(outputPanel)}>
            {outputPanel.collapsed ? (
              <CollapsedPane
                title="Output"
                badge={<Step n={3} />}
                across={wide}
                onExpand={outputPanel.expand}
              />
            ) : showExpected ? (
              <ResizablePanelGroup orientation="vertical">
                <ResizablePanel defaultSize="55%" id="output-actual" minSize="20%">
                  <OutputPane
                    result={result}
                    running={running}
                    stale={stale}
                    ready={ready}
                    highlights={[...highlight.output, ...marks(differences, 'missing')]}
                    onPointerPath={mode === 'off' ? undefined : highlight.onOutputPointer}
                    onCollapse={outputPanel.collapse}
                  />
                </ResizablePanel>
                <ResizableHandle withHandle />
                <ResizablePanel defaultSize="45%" id="output-expected" minSize="20%">
                  <ExpectedPane
                    value={expectedJson}
                    onChange={setExpectedJson}
                    differences={differences}
                    onUseOutput={output === null ? undefined : () => setExpectedJson(output)}
                    onClose={() => setShowExpected(false)}
                  />
                </ResizablePanel>
              </ResizablePanelGroup>
            ) : (
              <OutputPane
                result={result}
                running={running}
                stale={stale}
                ready={ready}
                highlights={highlight.output}
                onPointerPath={mode === 'off' ? undefined : highlight.onOutputPointer}
                    onCollapse={outputPanel.collapse}
              />
            )}
          </ResizablePanel>
        </ResizablePanelGroup>
        {showPerformance && (
          <PerformancePanel
            samples={samples}
            total={runCount}
            benchmark={benchmark}
            canBenchmark={ready && !running}
            onBenchmark={runRepeatedly}
            onClear={() => setSamples([])}
            onClose={() => setShowPerformance(false)}
          />
        )}
      </div>
    </div>
  );
}

type InputView = 'original' | 'processed';

/** Switches the input pane between the input as written and as the pre-processors left it. */
function InputViewToggle({
  view,
  onChange,
}: {
  view: InputView;
  onChange: (view: InputView) => void;
}) {
  return (
    <ToggleGroup
      type="single"
      variant="outline"
      size="sm"
      value={view}
      onValueChange={(value) => value && onChange(value as InputView)}
      aria-label="Show the input as written or as the pre-processors left it (read-only)"
    >
      <ToggleGroupItem value="original" className="px-2 text-xs">
        Original
      </ToggleGroupItem>
      <ToggleGroupItem value="processed" className="px-2 text-xs">
        Processed
      </ToggleGroupItem>
    </ToggleGroup>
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
  highlights: PathHighlight[];
  /** Picks the mapping that wrote the value under the mouse. */
  onPointerPath?: (path: string | null, action: 'hover' | 'click') => void;
  onCollapse: () => void;
}

function OutputPane({
  result,
  running,
  stale,
  ready,
  highlights,
  onPointerPath,
  onCollapse,
}: OutputPaneProps) {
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
      trailing={<CollapseButton title="Output" onClick={onCollapse} />}
      status={status}
      highlights={highlights}
      onPointerPath={onPointerPath}
      className={stale ? '[&_.cm-content]:opacity-60' : undefined}
    >
      {!result ? (
        <EmptyOutput ready={ready} />
      ) : result.kind === 'error' ? (
        <ErrorOutput result={result} />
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
            : 'Write an input and a spec, or pick one of the examples.'}
        </p>
      </div>
    </div>
  );
}

function ErrorOutput({ result }: { result: Extract<Result, { kind: 'error' }> }) {
  const { title, detail, problems, mappings } = result;
  return (
    <div className="h-full overflow-auto p-4">
      <div className="rounded-lg border border-destructive/30 bg-destructive/5 p-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-destructive">
          <CircleAlert className="size-4" />
          {title}
        </div>
        {problems.length > 0 ? (
          <ul className="mt-3 space-y-2 text-xs">
            {problems.map((problem, i) => (
              <li key={i} className="flex flex-wrap items-baseline gap-x-2 gap-y-1">
                <MappingChip index={problem.mapping} />
                <code className="font-mono text-[11px] text-muted-foreground">{problem.code}</code>
                <span className="basis-full leading-relaxed text-foreground/90">
                  {problem.description}
                </span>
              </li>
            ))}
          </ul>
        ) : (
          detail && (
            <div className="mt-3 space-y-2">
              {mappings.length > 0 && <MappingChip index={mappings[0]} />}
              <pre className="font-mono text-xs leading-relaxed whitespace-pre-wrap break-words text-foreground/90">
                {detail}
              </pre>
            </div>
          )
        )}
        {mappings.length > 0 && (
          <p className="mt-3 text-xs text-muted-foreground">
            Marked in red in the spec.
          </p>
        )}
      </div>
    </div>
  );
}

/** "Mapping #2", or "Spec" for a problem that is not in one mapping. */
function MappingChip({ index }: { index?: number }) {
  return (
    <Badge variant="outline" className="border-destructive/40 font-normal text-destructive">
      {index === undefined ? 'Spec' : `Mapping #${index}`}
    </Badge>
  );
}
