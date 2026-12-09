/** A spec as the library reads it: see the Documentation page. */
export interface TransformationModel {
  pathMappings: PathMapping[];
  lookupTables?: LookupTable[];
}

export interface PathMapping {
  source?: string | null;
  target: string;
  lookupTable?: string | null;
  additionalTransform?: {
    operator?: string | null;
    sourcePath?: string | null;
    constantSourceValue?: unknown;
  } | null;
}

export interface LookupTable {
  tableName: string;
  tableData: Record<string, unknown>;
}

/** The output of a run plus what each path mapping read and wrote, as normalized JsonPaths. */
export interface TracedTransformation {
  output: unknown;
  trace: MappingTrace[];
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
