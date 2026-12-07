import { Page, Spec, SpecSummary, TracedTransformation, TransformationModel } from './types';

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

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${BASE}${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(
      response.status,
      problem.title ?? response.statusText,
      // A problem has `detail`; Spring's fallback error body has `message`.
      problem.detail ?? problem.message ?? '',
    );
  }
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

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
  transform: (specification: TransformationModel, input: unknown) =>
    request<unknown>('/transform', { method: 'POST', body: json({ specification, input }) }),

  /** Like `transform`, plus the input paths each mapping read and the output paths it wrote. */
  trace: (specification: TransformationModel, input: unknown) =>
    request<TracedTransformation>('/transform/trace', {
      method: 'POST',
      body: json({ specification, input }),
    }),
};
