import { useEffect, useMemo, useRef } from 'react';
import CodeMirror, { EditorView, type Extension } from '@uiw/react-codemirror';
import { json, jsonParseLinter } from '@codemirror/lang-json';
import { linter, lintGutter, type Diagnostic } from '@codemirror/lint';
import { HighlightStyle, syntaxHighlighting } from '@codemirror/language';
import { tags } from '@lezer/highlight';
import { applyHighlights, highlightExtension, pathAt, type PathHighlight } from './highlight';

/** Colors come from the CSS variables in index.css, so the editor follows light and dark mode. */
const highlight = HighlightStyle.define([
  { tag: tags.propertyName, color: 'var(--syntax-key)' },
  { tag: tags.string, color: 'var(--syntax-string)' },
  { tag: tags.number, color: 'var(--syntax-number)' },
  { tag: [tags.bool, tags.null], color: 'var(--syntax-literal)', fontWeight: '500' },
  { tag: [tags.brace, tags.squareBracket, tags.separator], color: 'var(--syntax-punctuation)' },
]);

const theme = EditorView.theme({
  '&': {
    height: '100%',
    fontSize: '12.5px',
    backgroundColor: 'transparent',
    color: 'var(--foreground)',
  },
  '&.cm-focused': { outline: 'none' },
  '.cm-scroller': {
    fontFamily: 'var(--font-mono)',
    lineHeight: '1.65',
  },
  '.cm-content': { padding: '10px 0', caretColor: 'var(--primary)' },
  '.cm-cursor': { borderLeftColor: 'var(--primary)', borderLeftWidth: '2px' },
  '.cm-gutters': {
    backgroundColor: 'transparent',
    color: 'color-mix(in oklch, var(--muted-foreground) 70%, transparent)',
    border: 'none',
  },
  '.cm-lineNumbers .cm-gutterElement': { padding: '0 6px 0 12px', minWidth: '36px' },
  '.cm-activeLine': { backgroundColor: 'color-mix(in oklch, var(--accent) 55%, transparent)' },
  '.cm-activeLineGutter': { backgroundColor: 'transparent', color: 'var(--foreground)' },
  '&.cm-focused .cm-selectionBackground, .cm-selectionBackground, ::selection': {
    backgroundColor: 'color-mix(in oklch, var(--primary) 22%, transparent) !important',
  },
  '.cm-matchingBracket': {
    backgroundColor: 'color-mix(in oklch, var(--primary) 18%, transparent)',
    outline: 'none',
  },
  '.cm-foldGutter .cm-gutterElement': { padding: '0 4px', cursor: 'pointer' },
  '.cm-foldPlaceholder': {
    backgroundColor: 'var(--muted)',
    border: 'none',
    color: 'var(--muted-foreground)',
    padding: '0 6px',
    borderRadius: '4px',
  },
  '.cm-placeholder': { color: 'var(--muted-foreground)', fontStyle: 'italic' },
  '.cm-tooltip': {
    backgroundColor: 'var(--popover)',
    color: 'var(--popover-foreground)',
    border: '1px solid var(--border)',
    borderRadius: '8px',
    overflow: 'hidden',
  },
  '.cm-diagnostic-error': { borderLeftColor: 'var(--destructive)' },
  '.cm-lintRange-error': {
    backgroundImage: 'none',
    textDecoration: 'underline wavy var(--destructive)',
    textUnderlineOffset: '3px',
  },
  '.cm-panels': { backgroundColor: 'var(--card)', color: 'var(--foreground)' },
  '.cm-searchMatch': { backgroundColor: 'color-mix(in oklch, var(--syntax-number) 30%, transparent)' },
});

const parseLinter = jsonParseLinter();

/** Flags a JSON syntax error, but not an empty document: that is just not written yet. */
const jsonLinter = linter(
  (view): Diagnostic[] => (view.state.doc.toString().trim() ? parseLinter(view) : []),
  { delay: 300 },
);

interface JsonEditorProps {
  value: string;
  onChange?: (value: string) => void;
  readOnly?: boolean;
  placeholder?: string;
  ariaLabel: string;
  /** Shows line numbers and fold markers; off for small snippets. */
  gutters?: boolean;
  /** Fills the parent's height; otherwise the editor grows with its content. */
  fill?: boolean;
  /** Values to highlight, by normalized JsonPath; the first one is scrolled into view. */
  highlights?: PathHighlight[];
  /** The path of the value under the mouse when it moves or clicks; null when it leaves. */
  onPointerPath?: (path: string | null, action: 'hover' | 'click') => void;
}

const NO_HIGHLIGHTS: PathHighlight[] = [];

/** A JSON editor with highlighting, folding, bracket matching and inline parse errors. */
export function JsonEditor({
  value,
  onChange,
  readOnly = false,
  placeholder,
  ariaLabel,
  gutters = true,
  fill = true,
  highlights = NO_HIGHLIGHTS,
  onPointerPath,
}: JsonEditorProps) {
  const view = useRef<EditorView | null>(null);
  const pointer = useRef(onPointerPath);
  pointer.current = onPointerPath;

  const extensions = useMemo<Extension[]>(
    () => [
      json(),
      syntaxHighlighting(highlight),
      theme,
      highlightExtension,
      pointerEvents((path, action) => pointer.current?.(path, action)),
      EditorView.contentAttributes.of({ 'aria-label': ariaLabel }),
      ...(readOnly ? [] : [jsonLinter, lintGutter()]),
    ],
    [readOnly, ariaLabel],
  );

  // Runs after CodeMirror took the new value, so the paths resolve against the current text.
  useEffect(() => {
    if (view.current) applyHighlights(view.current, highlights);
  }, [highlights, value]);

  return (
    <CodeMirror
      value={value}
      onChange={onChange}
      readOnly={readOnly}
      editable={!readOnly}
      placeholder={placeholder}
      theme="none"
      height={fill ? '100%' : undefined}
      className={fill ? 'h-full min-h-0' : undefined}
      extensions={extensions}
      onCreateEditor={(created) => {
        view.current = created;
        applyHighlights(created, highlights);
      }}
      basicSetup={{
        lineNumbers: gutters,
        foldGutter: gutters,
        highlightActiveLine: !readOnly,
        highlightActiveLineGutter: !readOnly,
        autocompletion: false,
        closeBrackets: true,
        bracketMatching: !readOnly,
        indentOnInput: true,
        searchKeymap: true,
        tabSize: 2,
      }}
    />
  );
}

/** Reports the path under the mouse on move (only when it changes), on click and on leave. */
function pointerEvents(report: (path: string | null, action: 'hover' | 'click') => void) {
  let last: string | null = null;
  const at = (event: MouseEvent, view: EditorView) => {
    const pos = view.posAtCoords({ x: event.clientX, y: event.clientY });
    return pos === null ? null : pathAt(view.state, pos);
  };
  return EditorView.domEventHandlers({
    mousemove(event, view) {
      const path = at(event, view);
      if (path !== last) report((last = path), 'hover');
    },
    mouseleave() {
      if (last !== null) report((last = null), 'hover');
    },
    click(event, view) {
      report(at(event, view), 'click');
    },
  });
}
