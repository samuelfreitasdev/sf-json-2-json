import type { Mapping } from './types';

/**
 * Helpers for editing a mapping in a form. The form writes only the fields a mapping uses, so a
 * mapping it touched has no `null`s left; the mappings it did not touch stay as they were.
 */

/** Where a mapping's value comes from: a path in the input, or a constant. */
export type ValueFrom = 'path' | 'constant';

export const valueFrom = (mapping: Mapping): ValueFrom =>
  typeof mapping.source === 'string' ? 'path' : 'constant';

/** Where an operation's operand comes from: a fixed value, or a path in the input. */
export const operandFrom = (mapping: Mapping): ValueFrom =>
  typeof mapping.operation?.operandPath === 'string' ? 'path' : 'constant';

/**
 * A value as the form shows it: JSON for numbers, booleans and null, and the text itself for a
 * string, so `BRL` is shown without quotes.
 */
export function formatLiteral(value: unknown): string {
  if (value === undefined) return '';
  return typeof value === 'string' ? value : JSON.stringify(value);
}

/**
 * A value typed in the form: a number, `true`, `false` or `null` when it reads as one, anything else
 * as text. Quotes force text: `"10"` is the string `10`.
 */
export function parseLiteral(text: string): unknown {
  const trimmed = text.trim();
  if (/^-?\d+(\.\d+)?([eE][+-]?\d+)?$/.test(trimmed)) return Number(trimmed);
  if (trimmed === 'true' || trimmed === 'false' || trimmed === 'null') return JSON.parse(trimmed);
  if (/^".*"$/.test(trimmed)) {
    try {
      return JSON.parse(trimmed);
    } catch {
      return text;
    }
  }
  return text;
}

/** [mapping] with only the fields it uses: source or constant, target, lookup, operations. */
export function clean(mapping: Mapping): Mapping {
  const fromPath = typeof mapping.source === 'string';
  const operation = mapping.operation?.operator ? cleanOperation(mapping.operation) : undefined;
  return {
    ...(fromPath ? { source: mapping.source } : {}),
    target: mapping.target,
    ...(fromPath ? {} : { constant: mapping.constant ?? '' }),
    ...(mapping.lookup ? { lookup: mapping.lookup } : {}),
    ...(operation ? { operation } : {}),
    ...(mapping.operations ? { operations: mapping.operations } : {}),
  };
}

function cleanOperation({ operator, operand, operandPath }: NonNullable<Mapping['operation']>) {
  if (typeof operandPath === 'string') return { operator, operandPath };
  return operand === undefined || operand === null ? { operator } : { operator, operand };
}
