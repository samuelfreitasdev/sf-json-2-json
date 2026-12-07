export const pretty = (value: unknown) => JSON.stringify(value, null, 2);

export type Parsed = { ok: true; value: unknown } | { ok: false; error: string };

/** Parses a JSON text, or returns the parser's message. */
export function parseJson(text: string): Parsed {
  try {
    return { ok: true, value: JSON.parse(text) };
  } catch (error) {
    return { ok: false, error: error instanceof Error ? error.message : 'Invalid JSON' };
  }
}

/** Lines and size of a text, e.g. "24 lines · 1.2 KB". */
export function describeSize(text: string) {
  const lines = text ? text.split('\n').length : 0;
  const bytes = new Blob([text]).size;
  const size = bytes < 1024 ? `${bytes} B` : `${(bytes / 1024).toFixed(1)} KB`;
  return `${lines} ${lines === 1 ? 'line' : 'lines'} · ${size}`;
}
