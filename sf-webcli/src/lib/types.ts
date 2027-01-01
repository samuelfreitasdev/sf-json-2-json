/** A spec as the library reads it: see the Documentation page. */
export interface MappingSpec {
  mappings: Mapping[];
  lookups?: Record<string, Record<string, unknown>>;
  preProcessors?: ProcessorStep[];
  postProcessors?: ProcessorStep[];
}

/** A step that changes the whole input (pre) or output (post): a processor's name and its args. */
export interface ProcessorStep {
  processor: string;
  args?: Record<string, unknown>;
}

export interface Mapping {
  source?: string | null;
  target: string;
  lookup?: string | null;
  operation?: Operation | null;
  operations?: Operation[] | null;
  constant?: unknown;
}

export interface Operation {
  operator: string;
  operand?: unknown;
  operandPath?: string | null;
}

/** The output of a run plus what each mapping read and wrote, as normalized JsonPaths. */
export interface TracedTransformation {
  output: unknown;
  trace: MappingTrace[];
  /** The input after the pre-processors, which the trace's input paths point into; null without them. */
  input?: unknown;
}

/** What the mapping at `index` wrote; empty when it matched nothing. */
export interface MappingTrace {
  index: number;
  writes: TracedWrite[];
}

/** One value written to `target` (output), from `sources` and `operands` (input). */
export interface TracedWrite {
  sources: string[];
  target: string;
  operands: string[];
}

/** One version of a saved spec. */
export interface Spec {
  name: string;
  description?: string | null;
  specification: MappingSpec;
  version: number;
  isActive: boolean;
  createdAt?: string | null;
}

/** Every version of a spec, newest first. */
export interface SpecSummary {
  name: string;
  specifications: Spec[];
  currentVersion: number;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
}

/** An operator the engine knows, as `GET /api/operators` lists it. */
export interface OperatorInfo {
  name: string;
  /** The type of value it works on. */
  type: 'NUMBER' | 'WHOLE_NUMBER' | 'TEXT' | 'BOOLEAN';
  /** Whether it works on the source alone, with no operand. */
  unary: boolean;
}

export type PageType = 'list' | 'editor' | 'tester' | 'wiki';
