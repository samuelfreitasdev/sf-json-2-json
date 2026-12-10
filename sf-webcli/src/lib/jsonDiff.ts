/** How a value of the output differs from the expected one. */
export type DifferenceKind = 'changed' | 'missing' | 'unexpected';

/** One difference, at a normalized JsonPath (`$['a'][0]`), the notation of the trace. */
export interface Difference {
  path: string;
  kind: DifferenceKind;
}

/**
 * Where [actual] differs from [expected]: values that changed, values expected but missing, and
 * values not expected. Key order does not count; list elements are compared position by position.
 * A difference is reported at the outermost value that differs, not at each value inside it.
 */
export function jsonDiff(actual: unknown, expected: unknown, path = '$'): Difference[] {
  if (isObject(actual) && isObject(expected)) {
    const keys = [...new Set([...Object.keys(expected), ...Object.keys(actual)])];
    return keys.flatMap((key) => {
      const at = `${path}['${key}']`;
      if (!(key in actual)) return [{ path: at, kind: 'missing' as const }];
      if (!(key in expected)) return [{ path: at, kind: 'unexpected' as const }];
      return jsonDiff(actual[key], expected[key], at);
    });
  }
  if (Array.isArray(actual) && Array.isArray(expected)) {
    const length = Math.max(actual.length, expected.length);
    return Array.from({ length }, (_, i) => {
      const at = `${path}[${i}]`;
      if (i >= actual.length) return [{ path: at, kind: 'missing' as const }];
      if (i >= expected.length) return [{ path: at, kind: 'unexpected' as const }];
      return jsonDiff(actual[i], expected[i], at);
    }).flat();
  }
  return Object.is(actual, expected) || actual === expected ? [] : [{ path, kind: 'changed' }];
}

const isObject = (value: unknown): value is Record<string, unknown> =>
  typeof value === 'object' && value !== null && !Array.isArray(value);
