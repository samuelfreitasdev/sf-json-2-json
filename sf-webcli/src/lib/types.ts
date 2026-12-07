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
