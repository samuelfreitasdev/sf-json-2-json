import {
  Decoration,
  EditorView,
  StateEffect,
  StateField,
  type EditorState,
  type DecorationSet,
} from '@uiw/react-codemirror';
import { ensureSyntaxTree, foldedRanges, unfoldEffect } from '@codemirror/language';
import type { SyntaxNode } from '@lezer/common';

/** How a highlighted value took part in a mapping. */
export type HighlightKind = 'mapping' | 'source' | 'operand' | 'target' | 'error' | 'diff';

/** A value to highlight, named by its normalized JsonPath (`$['a'][0]['b']`), as the trace gives it. */
export interface PathHighlight {
  path: string;
  kind: HighlightKind;
}

interface Range {
  from: number;
  to: number;
}

const VALUES = new Set(['Object', 'Array', 'String', 'Number', 'True', 'False', 'Null']);

/**
 * The text range of every value in a JSON document, by normalized JsonPath: the same notation the
 * library's trace uses (`$['key'][index]`), so a traced path finds its value directly.
 */
export function valueRanges(state: EditorState): Map<string, Range> {
  const ranges = new Map<string, Range>();
  const tree = ensureSyntaxTree(state, state.doc.length, 200);
  const root = tree?.topNode.firstChild;
  if (!root) return ranges;

  const visit = (node: SyntaxNode, path: string) => {
    ranges.set(path, { from: node.from, to: node.to });
    if (node.name === 'Object') {
      for (let property = node.firstChild; property; property = property.nextSibling) {
        if (property.name !== 'Property') continue;
        const name = property.getChild('PropertyName');
        const value = property.lastChild;
        if (!name || !value || !VALUES.has(value.name)) continue;
        visit(value, `${path}['${keyOf(state, name)}']`);
      }
    } else if (node.name === 'Array') {
      let index = 0;
      for (let child = node.firstChild; child; child = child.nextSibling) {
        if (VALUES.has(child.name)) visit(child, `${path}[${index++}]`);
      }
    }
  };
  if (VALUES.has(root.name)) visit(root, '$');
  return ranges;
}

function keyOf(state: EditorState, name: SyntaxNode): string {
  const raw = state.sliceDoc(name.from, name.to);
  try {
    return JSON.parse(raw);
  } catch {
    return raw.slice(1, -1);
  }
}

/**
 * A traced path in the notation of [valueRanges]: the trace keeps a key the spec wrote in double
 * quotes (`$["a b"]`) as it was written.
 */
export function singleQuoted(path: string): string {
  return path.replace(/\["([^"]*)"\]/g, "['$1']");
}

/** The path of the innermost value at a position, or null outside every value. */
export function pathAt(state: EditorState, pos: number): string | null {
  let best: string | null = null;
  let size = Infinity;
  for (const [path, range] of valueRanges(state)) {
    if (range.from <= pos && pos <= range.to && range.to - range.from < size) {
      best = path;
      size = range.to - range.from;
    }
  }
  return best;
}

const setHighlights = StateEffect.define<PathHighlight[]>();

const marks: Record<HighlightKind, Decoration> = {
  mapping: Decoration.mark({ class: 'cm-hl cm-hl-mapping' }),
  source: Decoration.mark({ class: 'cm-hl cm-hl-source' }),
  operand: Decoration.mark({ class: 'cm-hl cm-hl-operand' }),
  target: Decoration.mark({ class: 'cm-hl cm-hl-target' }),
  error: Decoration.mark({ class: 'cm-hl cm-hl-error' }),
  diff: Decoration.mark({ class: 'cm-hl cm-hl-diff' }),
};

/** Keeps the highlighted values' marks; they follow edits until the next highlight is set. */
const highlightField = StateField.define<DecorationSet>({
  create: () => Decoration.none,
  update(decorations, transaction) {
    for (const effect of transaction.effects) {
      if (!effect.is(setHighlights)) continue;
      if (!effect.value.length) return Decoration.none;
      const ranges = valueRanges(transaction.state);
      return Decoration.set(
        effect.value.flatMap(({ path, kind }) => {
          const range = ranges.get(singleQuoted(path));
          return range && range.to > range.from ? [marks[kind].range(range.from, range.to)] : [];
        }),
        true,
      );
    }
    return decorations.map(transaction.changes);
  },
  provide: (field) => EditorView.decorations.from(field),
});

export const highlightExtension = [
  highlightField,
  EditorView.baseTheme({
    '.cm-hl': { borderRadius: '3px', transition: 'background-color 120ms' },
    '.cm-hl-mapping': { backgroundColor: 'color-mix(in oklch, var(--primary) 10%, transparent)' },
    '.cm-hl-source': {
      backgroundColor: 'color-mix(in oklch, var(--highlight-source) 32%, transparent)',
      outline: '1px solid color-mix(in oklch, var(--highlight-source) 60%, transparent)',
    },
    '.cm-hl-operand': {
      backgroundColor: 'color-mix(in oklch, var(--highlight-source) 14%, transparent)',
      outline: '1px dashed color-mix(in oklch, var(--highlight-source) 55%, transparent)',
    },
    '.cm-hl-target': {
      backgroundColor: 'color-mix(in oklch, var(--highlight-target) 30%, transparent)',
      outline: '1px solid color-mix(in oklch, var(--highlight-target) 60%, transparent)',
    },
    '.cm-hl-error': {
      backgroundColor: 'color-mix(in oklch, var(--destructive) 12%, transparent)',
      outline: '1px solid color-mix(in oklch, var(--destructive) 45%, transparent)',
    },
    '.cm-hl-diff': {
      backgroundColor: 'color-mix(in oklch, var(--destructive) 12%, transparent)',
      outline: '1px dashed color-mix(in oklch, var(--destructive) 55%, transparent)',
    },
  }),
];

/**
 * Highlights the given values, unfolds what hides them and scrolls the first one into view
 * (`nearest`, so a value already on screen does not move).
 */
export function applyHighlights(view: EditorView, highlights: PathHighlight[]) {
  if (!highlights.length) {
    if (view.state.field(highlightField).size) view.dispatch({ effects: setHighlights.of([]) });
    return;
  }
  const effects: StateEffect<unknown>[] = [setHighlights.of(highlights)];
  const ranges = valueRanges(view.state);
  const shown = highlights.flatMap((h) => ranges.get(h.path) ?? []);

  foldedRanges(view.state).between(0, view.state.doc.length, (from, to) => {
    if (shown.some((r) => r.from < to && r.to > from)) effects.push(unfoldEffect.of({ from, to }));
  });
  const first = highlights.find((h) => h.kind !== 'mapping' && ranges.has(h.path));
  if (first) effects.push(EditorView.scrollIntoView(ranges.get(first.path)!.from, { y: 'nearest' }));

  view.dispatch({ effects });
}
