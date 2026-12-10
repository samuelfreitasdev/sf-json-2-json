import { Page, Spec, SpecSummary, TracedTransformation, MappingSpec } from './types';

const BASE = '/api';

/** An error answered by the API as an RFC 9457 problem (title + detail). */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly title: string,
    readonly detail: string,
  ) {
    super(detail || title);
  }
}

/** How one call went, as the client saw it and as the server measured its own work. */
export interface Timing {
  /** From sending the request to having the parsed response, in milliseconds. */
  roundTripMs: number;
  /** The engine's own time, from the `Server-Timing` header; absent when the server sends none. */
  engineMs?: number;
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

  create: (body: Pick<Spec, 'name' | 'description' | 'specification'>) =>
    request<Spec>('/specification', { method: 'POST', body: json(body) }),

  /** Saves a new version and makes it the active one. */
  update: (body: Pick<Spec, 'name' | 'description' | 'specification'>) =>
    request<void>(`${spec(body.name)}/update`, { method: 'POST', body: json(body) }),

  remove: (name: string) => request<void>(spec(name), { method: 'DELETE' }),

  /** Runs a spec that does not need to be saved: used to debug a draft. */
  transform: (specification: MappingSpec, input: unknown) =>
    measured<unknown>('/transform', { method: 'POST', body: json({ specification, input }) }),

  /** Like `transform`, plus the input paths each mapping read and the output paths it wrote. */
  trace: (specification: MappingSpec, input: unknown) =>
    measured<TracedTransformation>('/transform/trace', {
      method: 'POST',
      body: json({ specification, input }),
    }),
};
