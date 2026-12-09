/** A spec as the library reads it: see the Documentation page. */
export interface TransformationModel {
  pathMappings: PathMapping[];
  lookupTables?: LookupTable[];
  preProcessors?: ProcessorCall[];
  postProcessors?: ProcessorCall[];
}

/** A step that changes the whole input (pre) or output (post): a processor's name and its args. */
export interface ProcessorCall {
  processor: string;
  args?: Record<string, unknown>;
}

export interface PathMapping {
  source?: string | null;
  target: string;
  lookupTable?: string | null;
  operation?: {
    operator: string;
    operand?: unknown;
    operandPath?: string | null;
  } | null;
  constant?: unknown;
}

export interface LookupTable {
  tableName: string;
  tableData: Record<string, unknown>;
}

/** The output of a run plus what each path mapping read and wrote, as normalized JsonPaths. */
export interface TracedTransformation {
  output: unknown;
  trace: MappingTrace[];
  /** The input after the pre-processors, which the trace's input paths point into; null without them. */
  input?: unknown;
}

/** What the path mapping at `index` wrote; empty when it matched nothing. */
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
  specification: TransformationModel;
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

export type PageType = 'list' | 'editor' | 'tester' | 'wiki';
