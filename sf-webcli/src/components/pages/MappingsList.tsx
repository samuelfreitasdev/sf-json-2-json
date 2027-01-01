import { TriangleAlert } from 'lucide-react';
import type { Mapping, MappingTrace } from '../../lib/types';
import { cn } from '../ui/utils';
import type { MappingHighlight } from './MappingHighlight';
import { CloseButton } from './CollapsiblePane';

interface MappingsListProps {
  mappings: Mapping[];
  /** The trace of the last run, or null before one. */
  trace: MappingTrace[] | null;
  highlight: MappingHighlight;
  onClose: () => void;
}

/**
 * The spec's mappings, one row each, with what each read and wrote in the last run. A mapping that
 * wrote nothing is flagged: its source matched nothing in this input.
 */
export function MappingsList({ mappings, trace, highlight, onClose }: MappingsListProps) {
  const silent = trace?.filter((t) => t.writes.length === 0).length ?? 0;
  return (
    <section aria-label="Mappings" className="flex h-full min-h-0 flex-col bg-card">
      <header className="flex h-9 shrink-0 items-center gap-2 border-b px-3 text-xs">
        <h2 className="font-semibold">Mappings</h2>
        <span className="truncate text-muted-foreground">
          {!trace
            ? 'run to see what each one read and wrote'
            : silent
              ? `${silent} wrote nothing`
              : 'what each one read → wrote'}
        </span>
        <div className="ml-auto">
          <CloseButton title="Mappings" onClick={onClose} />
        </div>
      </header>
      <ol
        className="min-h-0 flex-1 overflow-auto py-1 font-mono text-xs"
        onPointerLeave={() => highlight.select(null, 'hover')}
      >
        {mappings.map((mapping, index) => {
          const writes = trace?.find((t) => t.index === index)?.writes;
          const reads = writes && new Set(writes.flatMap((w) => w.sources)).size;
          const active = highlight.index === index;
          return (
            <li key={index}>
              <button
                type="button"
                className={cn(
                  'flex w-full items-center gap-2 px-3 py-1 text-left hover:bg-muted',
                  active && 'bg-primary/10',
                )}
                onPointerEnter={() => highlight.select(index, 'hover')}
                onFocus={() => highlight.select(index, 'hover')}
                onClick={() => highlight.select(index, 'click')}
              >
                <span className="w-7 shrink-0 text-right text-muted-foreground">#{index}</span>
                <span className="min-w-0 flex-1 truncate" title={describe(mapping)}>
                  {describe(mapping)}
                </span>
                {writes &&
                  (writes.length === 0 ? (
                    <span className="flex shrink-0 items-center gap-1 font-sans text-destructive">
                      <TriangleAlert className="size-3.5" />
                      wrote nothing
                    </span>
                  ) : (
                    <span className="shrink-0 font-sans text-muted-foreground tabular-nums">
                      {reads} → {writes.length}
                    </span>
                  ))}
              </button>
            </li>
          );
        })}
      </ol>
    </section>
  );
}

/** "$.order.id → $.invoice.number · DIVIDE", or "BRL → $.invoice.currency" for a constant. */
function describe(mapping: Mapping) {
  const from = mapping.source ?? JSON.stringify(mapping.constant ?? null);
  const operators = mapping.operations?.map((o) => o.operator) ?? [mapping.operation?.operator];
  const extras = [...operators, mapping.lookup && `lookup ${mapping.lookup}`]
    .filter(Boolean)
    .join(' · ');
  return `${from} → ${mapping.target}${extras ? ` · ${extras}` : ''}`;
}
