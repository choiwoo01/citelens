/**
 * @citelens-id: CL-SHR-API-001
 * @citelens-feature: shared
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회
 * @citelens-reqs: SHARED, NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-API-001.md
 * @citelens-depends-on: CL-SHR-MDL-001
 * @citelens-endpoints: GET /api/v1/system/meta
 */
import type { ProblemDetail, SystemMeta } from '@/shared/model/problemDetail';

export class ApiError extends Error {
  public readonly problem: ProblemDetail;

  constructor(problem: ProblemDetail) {
    super(problem.detail || problem.title);
    this.name = 'ApiError';
    this.problem = problem;
  }
}

function isProblemDetail(value: unknown): value is ProblemDetail {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return (
    typeof candidate.status === 'number' &&
    typeof candidate.title === 'string' &&
    typeof candidate.errorCode === 'string'
  );
}

export async function apiGetJson<T>(path: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(path, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal,
  });

  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    if (isProblemDetail(body)) {
      throw new ApiError(body);
    }
    throw new ApiError({
      type: 'about:blank',
      title: response.statusText || 'Request failed',
      status: response.status,
      detail: `HTTP ${response.status} error for ${path}`,
      errorCode: 'HTTP_ERROR',
      traceId: 'none',
    });
  }

  return (await response.json()) as T;
}

export async function apiGetJsonOptional<T>(path: string, signal?: AbortSignal): Promise<T | null> {
  const response = await fetch(path, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal,
  });
  if (response.status === 204) {
    return null;
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    if (isProblemDetail(body)) {
      throw new ApiError(body);
    }
    throw new ApiError({
      type: 'about:blank',
      title: response.statusText || 'Request failed',
      status: response.status,
      detail: `HTTP ${response.status} error for ${path}`,
      errorCode: 'HTTP_ERROR',
      traceId: 'none',
    });
  }
  return (await response.json()) as T;
}

export function fetchSystemMeta(signal?: AbortSignal): Promise<SystemMeta> {
  return apiGetJson<SystemMeta>('/api/v1/system/meta', signal);
}

export async function apiPostJson<T>(
  path: string,
  body?: unknown,
  signal?: AbortSignal
): Promise<T> {
  const response = await fetch(path, {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
    signal,
  });

  if (!response.ok) {
    const errBody: unknown = await response.json().catch(() => null);
    if (isProblemDetail(errBody)) {
      throw new ApiError(errBody);
    }
    throw new ApiError({
      type: 'about:blank',
      title: response.statusText || 'Request failed',
      status: response.status,
      detail: `HTTP ${response.status} error for ${path}`,
      errorCode: 'HTTP_ERROR',
      traceId: 'none',
    });
  }

  return (await response.json()) as T;
}
