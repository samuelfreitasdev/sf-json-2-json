import { Gauge, Loader2, Repeat, Trash2 } from 'lucide-react';
import type { Timing } from '../../lib/api';
import { formatBytes, formatMs, percentile } from '../../lib/format';
import { Button } from '../ui/button';
import { RunsChart } from './RunsChart';

/** One successful run of the Debugger, and what it cost. */
export interface RunSample {
  /** Which spec and input it ran ({@link runKey}): the statistics only mix runs of the same. */
  key: string;
  traced: boolean;
  timing: Timing;
}

/** How many runs the chart keeps. */
export const KEPT_RUNS = 40;
/** How many runs "Run 20×" makes in a row. */
export const BENCHMARK_RUNS = 20;

/** A short fingerprint of a spec and its input (FNV-1a), to tell which runs ran the same. */
export function runKey(text: string) {
  let hash = 0x811c9dc5;
  for (let i = 0; i < text.length; i++) {
    hash ^= text.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return (hash >>> 0).toString(16);
}

interface PerformancePanelProps {
  /** The runs kept, oldest first; [total] is how many there were since the page opened. */
  samples: RunSample[];
  total: number;
  /** Progress of "Run 20×", while it runs. */
  benchmark: { done: number; total: number } | null;
  canBenchmark: boolean;
  onBenchmark: () => void;
  onClear: () => void;
}

/**
 * How long the Debugger's runs take: statistics over the runs of the current spec and input, and a
 * chart of the latest runs that splits the engine's time from the network and JSON time.
 */
export function PerformancePanel({
  samples,
  total,
  benchmark,
  canBenchmark,
  onBenchmark,
  onClear,
}: PerformancePanelProps) {
  const latest = samples[samples.length - 1];
  const same = latest ? samples.filter((s) => s.key === latest.key) : [];
  const roundTrips = same.map((s) => s.timing.roundTripMs);
  const engine = same.flatMap((s) => (s.timing.engineMs === undefined ? [] : [s.timing.engineMs]));
  const overhead = same.flatMap((s) =>
    s.timing.engineMs === undefined ? [] : [s.timing.roundTripMs - s.timing.engineMs],
  );

  return (
    <section
      aria-label="Performance"
      className="flex shrink-0 flex-col rounded-xl border bg-card shadow-sm lg:h-60"
    >
      <header className="flex flex-wrap items-center gap-x-3 gap-y-1 border-b px-3 py-2">
        <Gauge className="size-4 text-muted-foreground" />
        <h2 className="text-sm font-medium">Performance</h2>
        <p className="text-xs text-muted-foreground">
          {latest
            ? `Medians of the ${same.length} run${same.length === 1 ? '' : 's'} of this spec and input`
            : 'Run the spec to see how long it takes'}
        </p>
        <div className="ml-auto flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={onBenchmark}
            disabled={!canBenchmark || !!benchmark}
          >
            {benchmark ? <Loader2 className="animate-spin" /> : <Repeat />}
            {benchmark ? `Running ${benchmark.done}/${benchmark.total}` : `Run ${BENCHMARK_RUNS}×`}
          </Button>
          <Button
            variant="ghost"
            size="sm"
            onClick={onClear}
            disabled={samples.length === 0 || !!benchmark}
          >
            <Trash2 />
            Clear
          </Button>
        </div>
      </header>
      <div className="flex min-h-0 flex-1 flex-col gap-4 p-3 lg:flex-row">
        <div className="grid shrink-0 grid-cols-2 gap-2 lg:w-[25rem]">
          <Stat
            label="Engine"
            value={median(engine)}
            spread={spread(engine)}
            empty={latest ? 'not sent by the server' : undefined}
          />
          <Stat label="Round trip" value={median(roundTrips)} spread={spread(roundTrips)} />
          <Stat
            label="Network + JSON"
            value={median(overhead)}
            spread={share(overhead, roundTrips)}
          />
          <Stat
            label="Response"
            value={latest && formatBytes(latest.timing.responseBytes)}
            spread={latest && `request ${formatBytes(latest.timing.requestBytes)}`}
          />
        </div>
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <Legend />
          <RunsChart
            samples={samples}
            firstRun={total - samples.length + 1}
            slots={KEPT_RUNS}
            currentKey={latest?.key ?? ''}
          />
          <RunsTable samples={samples} firstRun={total - samples.length + 1} />
        </div>
      </div>
    </section>
  );
}

function Stat({
  label,
  value,
  spread,
  empty,
}: {
  label: string;
  value?: string;
  spread?: string;
  empty?: string;
}) {
  return (
    <div className="rounded-lg border bg-background/60 px-3 py-2">
      <div className="text-xs text-muted-foreground">{label}</div>
      <div className="text-lg font-semibold">{value ?? '—'}</div>
      <div className="truncate text-xs text-muted-foreground">{value ? spread : empty}</div>
    </div>
  );
}

function Legend() {
  return (
    <div className="flex items-center gap-4 pl-11 text-xs text-muted-foreground">
      <span className="flex items-center gap-1.5">
        <span className="size-2.5 rounded-sm bg-chart-emphasis" />
        Engine (server)
      </span>
      <span className="flex items-center gap-1.5">
        <span className="size-2.5 rounded-sm bg-chart-context" />
        Network + JSON
      </span>
      <span>Faded: an earlier spec or input</span>
    </div>
  );
}

/** The chart's values as a table, for screen readers. */
function RunsTable({ samples, firstRun }: { samples: RunSample[]; firstRun: number }) {
  return (
    <table className="sr-only">
      <caption>Time of each run, oldest first</caption>
      <thead>
        <tr>
          <th>Run</th>
          <th>Engine</th>
          <th>Round trip</th>
          <th>Response</th>
        </tr>
      </thead>
      <tbody>
        {samples.map((sample, index) => (
          <tr key={firstRun + index}>
            <td>{firstRun + index}</td>
            <td>{sample.timing.engineMs === undefined ? '—' : formatMs(sample.timing.engineMs)}</td>
            <td>{formatMs(sample.timing.roundTripMs)}</td>
            <td>{formatBytes(sample.timing.responseBytes)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

const median = (values: number[]) => {
  const value = percentile(values, 50);
  return value === undefined ? undefined : formatMs(value);
};

/** "p95 6.10 ms · min 5.20 ms", or nothing for a single run. */
function spread(values: number[]) {
  if (values.length < 2) return values.length === 1 ? 'one run' : undefined;
  return `p95 ${formatMs(percentile(values, 95)!)} · min ${formatMs(Math.min(...values))}`;
}

/** "42% of the round trip". */
function share(part: number[], whole: number[]) {
  const p = percentile(part, 50);
  const w = percentile(whole, 50);
  return p === undefined || !w ? undefined : `${Math.round((p / w) * 100)}% of the round trip`;
}
