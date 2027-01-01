import { useEffect, useMemo, useState } from 'react';
import { Highlighter } from 'lucide-react';
import type { MappingTrace } from '../../lib/types';
import { singleQuoted, type PathHighlight } from '../json/highlight';
import { ToggleGroup, ToggleGroupItem } from '../ui/toggle-group';
import { Badge } from '../ui/badge';

/** Off, on the mapping under the mouse, or on the mapping clicked last (Esc clears it). */
export type HighlightMode = 'off' | 'hover' | 'click';

const MAPPING = /^\$\['mappings'\]\[(\d+)\]/;

export interface MappingHighlight {
  /** The mapping highlighted, or null. */
  index: number | null;
  spec: PathHighlight[];
  input: PathHighlight[];
  output: PathHighlight[];
  /** For the Spec pane's editor: picks the mapping under the mouse or the one clicked. */
  onSpecPointer: (path: string | null, action: 'hover' | 'click') => void;
  /** For the Output pane's editor: picks the mapping that wrote the value under the mouse. */
  onOutputPointer: (path: string | null, action: 'hover' | 'click') => void;
  /** For a list of mappings: picks the mapping at [index] (null: none). */
  select: (index: number | null, action: 'hover' | 'click') => void;
}

const NONE: PathHighlight[] = [];

/**
 * Which mapping of the spec is highlighted, and the values it read from the input and wrote
 * to the output according to the trace of the last run (null while there is no current trace).
 */
export function useMappingHighlight(
  mode: HighlightMode,
  trace: MappingTrace[] | null,
): MappingHighlight {
  const [hovered, setHovered] = useState<number | null>(null);
  const [pinned, setPinned] = useState<number | null>(null);

  useEffect(() => {
    setHovered(null);
    setPinned(null);
  }, [mode]);

  useEffect(() => {
    if (mode !== 'click') return;
    const onKey = (event: KeyboardEvent) => event.key === 'Escape' && setPinned(null);
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [mode]);

  const index = mode === 'hover' ? hovered : mode === 'click' ? pinned : null;

  const highlights = useMemo(() => {
    if (index === null) return { spec: NONE, input: NONE, output: NONE };
    const writes = trace?.find((t) => t.index === index)?.writes ?? [];
    const sources = new Set(writes.flatMap((w) => w.sources));
    const operands = new Set(writes.flatMap((w) => w.operands).filter((p) => !sources.has(p)));
    return {
      spec: [{ path: `$['mappings'][${index}]`, kind: 'mapping' as const }],
      input: [
        ...[...sources].map((path) => ({ path, kind: 'source' as const })),
        ...[...operands].map((path) => ({ path, kind: 'operand' as const })),
      ],
      output: writes.map((w) => ({ path: w.target, kind: 'target' as const })),
    };
  }, [index, trace]);

  const select = (at: number | null, action: 'hover' | 'click') => {
    if (mode === 'hover' && action === 'hover') setHovered(at);
    if (mode === 'click' && action === 'click') setPinned(at);
  };

  const onSpecPointer = (path: string | null, action: 'hover' | 'click') => {
    const match = path?.match(MAPPING);
    select(match ? Number(match[1]) : null, action);
  };

  const onOutputPointer = (path: string | null, action: 'hover' | 'click') =>
    select(path === null ? null : writerOf(path, trace), action);

  return { index, ...highlights, onSpecPointer, onOutputPointer, select };
}

/**
 * The mapping that wrote the output value at [path], or the value it is part of: the last one, as
 * a later write replaces an earlier one. Null when no mapping wrote it.
 */
function writerOf(path: string, trace: MappingTrace[] | null): number | null {
  let writer: number | null = null;
  let depth = -1;
  for (const { index, writes } of trace ?? []) {
    for (const { target } of writes) {
      const written = singleQuoted(target);
      const inside = path === written || path.startsWith(written + '[');
      if (inside && written.length >= depth) {
        writer = index;
        depth = written.length;
      }
    }
  }
  return writer;
}

/** The highlight mode switch for the Debugger toolbar. */
export function HighlightModeToggle({
  mode,
  onChange,
}: {
  mode: HighlightMode;
  onChange: (mode: HighlightMode) => void;
}) {
  return (
    <div className="flex items-center gap-1.5">
      <Highlighter className="size-4 text-muted-foreground" aria-hidden />
      <ToggleGroup
        type="single"
        variant="outline"
        size="sm"
        value={mode}
        onValueChange={(value) => value && onChange(value as HighlightMode)}
        aria-label="Highlight what a mapping reads and writes"
      >
        <ToggleGroupItem value="off" title="No highlighting" className="px-2.5 text-xs">
          Off
        </ToggleGroupItem>
        <ToggleGroupItem value="hover" title="Highlight what the mapping under the mouse reads and writes" className="px-2.5 text-xs">
          Hover
        </ToggleGroupItem>
        <ToggleGroupItem value="click" title="Highlight what the mapping you click reads and writes" className="px-2.5 text-xs">
          Click
        </ToggleGroupItem>
      </ToggleGroup>
    </div>
  );
}

/** Says what the highlighted mapping touched, for the Spec pane's header. */
export function HighlightSummary({
  highlight,
  traced,
}: {
  highlight: MappingHighlight;
  traced: boolean;
}) {
  if (highlight.index === null) return null;
  const read = highlight.input.filter((h) => h.kind === 'source').length;
  const operands = highlight.input.length - read;
  const written = highlight.output.length;
  const text = !traced
    ? 'run to see its values'
    : written === 0
      ? 'wrote nothing'
      : `${plural(read, 'value')}${operands ? ` + ${plural(operands, 'operand')}` : ''} → ${plural(written, 'position')}`;
  return (
    <Badge variant="outline" className="mr-1 min-w-0 shrink gap-1 font-normal" title={text}>
      <span className="font-medium">#{highlight.index}</span>
      <span className="truncate text-muted-foreground">{text}</span>
    </Badge>
  );
}

const plural = (n: number, word: string) => `${n} ${word}${n === 1 ? '' : 's'}`;
