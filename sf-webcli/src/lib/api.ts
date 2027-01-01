import {
  Page,
  Spec,
  SpecSummary,
  TracedTransformation,
  MappingSpec,
  OperatorInfo,
} from './types';

const BASE = '/api';

/** One problem of an invalid spec; `mapping` is the index of the mapping it is in, if any. */
export interface SpecProblem {
  code: string;
  description: string;
  mapping?: number;
}

/** An error answered by the API as an RFC 9457 problem (title + detail). */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly title: string,
    readonly detail: string,
    /** What is wrong with an invalid spec, one problem each. */
    readonly errors: SpecProblem[] = [],
    /** The index of the mapping that failed on the input. */
    readonly mapping?: number,
  ) {
    super(detail || title);
  }

  /** The indexes of the mappings at fault, in order, without repeats. */
  get mappings(): number[] {
    const all = [...this.errors.map((e) => e.mapping), this.mapping];
    return [...new Set(all.filter((m): m is number => typeof m === 'number'))];
  }
}

/** How one call went, as the client saw it and as the server measured its own work. */
export interface Timing {
  /** From sending the request to having the parsed response, in milliseconds. */
  roundTripMs: number;
  /** The engine's own time, from the `Server-Timing` header; absent when the server sends none. */
  engineMs?: number;
  /** Bytes the engine allocated, from the `X-Allocated-Bytes` header (prototype). */
  allocatedBytes?: number;
  /** Sizes of the request and response bodies, in bytes. */
  requestBytes: number;
  responseBytes: number;
}

export interface Measured<T> {
  value: T;
  timing: Timing;
}

async function failure(response: Response): Promise<ApiError> {
  const problem = await response.json().catch(() => ({}));
  return new ApiError(
    response.status,
    problem.title ?? response.statusText,
    // A problem has `detail`; Spring's fallback error body has `message`.
    problem.detail ?? problem.message ?? '',
    Array.isArray(problem.errors) ? problem.errors : [],
    typeof problem.mapping === 'number' ? problem.mapping : undefined,
  );
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  return (await measured<T>(path, init)).value;
}

/** Like `request`, and also tells how long the call took and how large its bodies were. */
async function measured<T>(path: string, init?: RequestInit): Promise<Measured<T>> {
  const started = performance.now();
  const response = await fetch(`${BASE}${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  });
  if (!response.ok) throw await failure(response);
  const text = await response.text();
  const value = (text ? JSON.parse(text) : undefined) as T;
  return {
    value,
    timing: {
      roundTripMs: performance.now() - started,
      engineMs: engineTime(response.headers.get('Server-Timing')),
      allocatedBytes: Number(response.headers.get('X-Allocated-Bytes')) || undefined,
      requestBytes: typeof init?.body === 'string' ? byteLength(init.body) : 0,
      responseBytes: byteLength(text),
    },
  };
}

/** The `dur` of the `transform` metric in a `Server-Timing` header (`transform;dur=5.432`). */
function engineTime(header: string | null): number | undefined {
  const match = header?.match(/(?:^|,)\s*transform\s*;[^,]*?\bdur=([\d.]+)/);
  return match ? Number(match[1]) : undefined;
}

const encoder = new TextEncoder();
const byteLength = (text: string) => encoder.encode(text).length;

const json = (body: unknown) => JSON.stringify(body);
const spec = (name: string) => `/specification/${encodeURIComponent(name)}`;

export const api = {
  list: (q = '', page = 0, size = 100) =>
    request<Page<Spec>>(`/specification?q=${encodeURIComponent(q)}&page=${page}&size=${size}`),

  get: (name: string) => request<SpecSummary>(spec(name)),

  /** The operators the engine knows, for the spec builder to offer. */
  operators: () => request<OperatorInfo[]>('/operators'),

  create: (body: Pick<Spec, 'name' | 'description' | 'specification'>) =>
    request<Spec>('/specification', { method: 'POST', body: json(body) }),

  /** Saves a new version and makes it the active one. */
  update: (body: Pick<Spec, 'name' | 'description' | 'specification'>) =>
    request<void>(`${spec(body.name)}/update`, { method: 'POST', body: json(body) }),

  remove: (name: string) => request<void>(spec(name), { method: 'DELETE' }),

  /** Runs a spec that does not need to be saved: used to debug a draft. */
  transform: (specification: MappingSpec, input: unknown, directPaths = true, compact = true) =>
    measured<unknown>(`/transform?directPaths=${directPaths}&compact=${compact}`, {
      method: 'POST',
      body: json({ specification, input }),
    }),

  /** Like `transform`, plus the input paths each mapping read and the output paths it wrote. */
  trace: (specification: MappingSpec, input: unknown, directPaths = true, compact = true) =>
    measured<TracedTransformation>(`/transform/trace?directPaths=${directPaths}&compact=${compact}`, {
      method: 'POST',
      body: json({ specification, input }),
    }),
};
