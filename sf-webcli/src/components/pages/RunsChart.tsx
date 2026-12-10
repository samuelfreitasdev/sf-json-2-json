import { useLayoutEffect, useRef, useState } from 'react';
import { formatBytes, formatMs } from '../../lib/format';
import type { RunSample } from './PerformancePanel';

interface RunsChartProps {
  /** The runs to draw, oldest first, each numbered from [firstRun]. */
  samples: RunSample[];
  firstRun: number;
  /** How many columns the chart has room for: new runs fill it from the left. */
  slots: number;
  /** The spec and input of the latest run: runs of others are drawn faded. */
  currentKey: string;
  /** The pinned baseline's median engine time, drawn as a dashed line. */
  baselineMs?: number;
}

const HEIGHT = 132;
const MARGIN = { top: 8, right: 8, bottom: 18, left: 44 };
const GAP = 2; // surface gap between the stacked segments

/**
 * One stacked column per run: the engine's time (the emphasis color) under the time spent on the
 * network and on reading and writing JSON (gray), together the round trip seen by the browser.
 */
export function RunsChart({ samples, firstRun, slots, currentKey, baselineMs }: RunsChartProps) {
  const box = useRef<HTMLDivElement>(null);
  const width = useWidth(box);
  const [hovered, setHovered] = useState<number | null>(null);

  const plotWidth = Math.max(0, width - MARGIN.left - MARGIN.right);
  const plotHeight = HEIGHT - MARGIN.top - MARGIN.bottom;
  const baseline = MARGIN.top + plotHeight;
  const band = plotWidth / slots;
  const barWidth = Math.max(2, Math.min(24, band - GAP));
  const ticks = niceTicks(
    Math.max(...samples.map((s) => s.timing.roundTripMs), baselineMs ?? 0, 1),
  );
  const top = ticks[ticks.length - 1];
  const y = (ms: number) => baseline - (ms / top) * plotHeight;
  const slotX = (index: number) => MARGIN.left + index * band + (band - barWidth) / 2;

  return (
    <div ref={box} className="relative min-w-0 flex-1" onPointerLeave={() => setHovered(null)}>
      {width > 0 && (
        <svg width={width} height={HEIGHT} role="img" aria-label="Time of each run">
          {ticks.map((tick) => (
            <g key={tick}>
              <line
                x1={MARGIN.left}
                x2={width - MARGIN.right}
                y1={y(tick)}
                y2={y(tick)}
                className="stroke-border"
                strokeWidth={1}
              />
              <text
                x={MARGIN.left - 6}
                y={y(tick)}
                dy="0.32em"
                textAnchor="end"
                className="fill-muted-foreground text-[10px] tabular-nums"
              >
                {tick.toLocaleString('en')} ms
              </text>
            </g>
          ))}
          {hovered !== null && (
            <rect
              x={MARGIN.left + hovered * band}
              y={MARGIN.top}
              width={band}
              height={plotHeight}
              className="fill-muted"
            />
          )}
          {samples.map((sample, index) => {
            const { roundTripMs, engineMs } = sample.timing;
            const x = slotX(index);
            const engineTop = engineMs === undefined ? baseline : y(engineMs);
            const overheadBottom = engineMs === undefined ? baseline : engineTop - GAP;
            const hasOverhead = y(roundTripMs) < overheadBottom - 1;
            return (
              <g key={firstRun + index} opacity={sample.key === currentKey ? 1 : 0.35}>
                {engineMs !== undefined && (
                  <path
                    d={column(x, engineTop, baseline, barWidth, !hasOverhead)}
                    className="fill-chart-emphasis"
                  />
                )}
                {hasOverhead && (
                  <path
                    d={column(x, y(roundTripMs), overheadBottom, barWidth, true)}
                    className="fill-chart-context"
                  />
                )}
              </g>
            );
          })}
          {baselineMs !== undefined && (
            <line
              x1={MARGIN.left}
              x2={width - MARGIN.right}
              y1={y(baselineMs)}
              y2={y(baselineMs)}
              className="stroke-foreground/70"
              strokeWidth={1.5}
              strokeDasharray="4 3"
            />
          )}
          {samples.length > 0 && (
            <>
              <RunLabel x={slotX(0) + barWidth / 2} run={firstRun} />
              {samples.length > 1 && (
                <RunLabel
                  x={slotX(samples.length - 1) + barWidth / 2}
                  run={firstRun + samples.length - 1}
                />
              )}
            </>
          )}
          {samples.map((sample, index) => (
            <rect
              key={firstRun + index}
              x={MARGIN.left + index * band}
              y={MARGIN.top}
              width={band}
              height={plotHeight}
              fill="transparent"
              tabIndex={0}
              aria-label={describe(sample, firstRun + index)}
              className="outline-none"
              onPointerEnter={() => setHovered(index)}
              onFocus={() => setHovered(index)}
              onBlur={() => setHovered(null)}
            />
          ))}
        </svg>
      )}
      {hovered !== null && samples[hovered] && (
        <RunTooltip
          sample={samples[hovered]}
          run={firstRun + hovered}
          left={Math.min(Math.max(slotX(hovered) + barWidth / 2, 90), width - 90)}
        />
      )}
    </div>
  );
}

function RunLabel({ x, run }: { x: number; run: number }) {
  return (
    <text
      x={x}
      y={HEIGHT - 4}
      textAnchor="middle"
      className="fill-muted-foreground text-[10px] tabular-nums"
    >
      #{run}
    </text>
  );
}

function RunTooltip({ sample, run, left }: { sample: RunSample; run: number; left: number }) {
  const { roundTripMs, engineMs, responseBytes } = sample.timing;
  return (
    <div
      className="pointer-events-none absolute top-0 z-10 w-max -translate-x-1/2 whitespace-nowrap rounded-md border bg-popover px-2.5 py-2 text-xs shadow-md"
      style={{ left }}
    >
      <div className="mb-1 text-muted-foreground">
        Run #{run}
        {sample.traced && ' · traced'}
      </div>
      {engineMs !== undefined && (
        <TooltipRow color="bg-chart-emphasis" value={formatMs(engineMs)} label="engine" />
      )}
      {engineMs !== undefined && (
        <TooltipRow
          color="bg-chart-context"
          value={formatMs(roundTripMs - engineMs)}
          label="network + JSON"
        />
      )}
      <TooltipRow value={formatMs(roundTripMs)} label="round trip" />
      <TooltipRow value={formatBytes(responseBytes)} label="response" />
    </div>
  );
}

function TooltipRow({ color, value, label }: { color?: string; value: string; label: string }) {
  return (
    <div className="flex items-center gap-1.5 py-px">
      <span className={`h-0.5 w-2.5 rounded-full ${color ?? 'bg-transparent'}`} />
      <span className="font-semibold tabular-nums">{value}</span>
      <span className="text-muted-foreground">{label}</span>
    </div>
  );
}

/** What a run took, for its accessible name. */
function describe(sample: RunSample, run: number) {
  const { roundTripMs, engineMs, responseBytes } = sample.timing;
  const engine = engineMs === undefined ? '' : `engine ${formatMs(engineMs)}, `;
  return `Run ${run}: ${engine}round trip ${formatMs(roundTripMs)}, response ${formatBytes(responseBytes)}`;
}

/** A column from [top] down to [bottom], its top corners rounded when [round]. */
function column(x: number, top: number, bottom: number, width: number, round: boolean) {
  const height = bottom - top;
  if (height <= 0) return '';
  const r = round ? Math.min(4, height, width / 2) : 0;
  return (
    `M${x},${bottom} V${top + r} Q${x},${top} ${x + r},${top} ` +
    `H${x + width - r} Q${x + width},${top} ${x + width},${top + r} V${bottom} Z`
  );
}

/** Up to five round ticks from 0 that reach [max]: 0, 5, 10, 15. */
function niceTicks(max: number) {
  const rough = max / 4;
  const power = 10 ** Math.floor(Math.log10(rough));
  const step = [1, 2, 2.5, 5, 10].map((m) => m * power).find((s) => s >= rough) ?? power * 10;
  const count = Math.ceil(max / step);
  return Array.from({ length: count + 1 }, (_, i) => Number((i * step).toPrecision(12)));
}

/** The width of [element], kept up to date. */
function useWidth(element: React.RefObject<HTMLElement | null>) {
  const [width, setWidth] = useState(0);
  useLayoutEffect(() => {
    if (!element.current) return;
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(element.current);
    return () => observer.disconnect();
  }, [element]);
  return width;
}
