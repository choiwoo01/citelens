/**
 * @citelens-id: CL-LNS-API-002
 * @citelens-feature: lens
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: Diff Lens 비교·종합 및 저자 목록·관점 진화 궤적 REST API 클라이언트
 * @citelens-reqs: FR-403, FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-API-002.md
 * @citelens-depends-on: CL-LNS-MDL-002, CL-SHR-API-001
 * @citelens-endpoints: POST /api/v1/lenses/compare, GET /api/v1/papers/{paperId}/authors, GET /api/v1/authors/{authorId}/trajectory, POST /api/v1/authors/{authorId}/trajectory/jobs
 */
import type {
  AuthorTrajectoryResponse,
  DiffLensRequest,
  DiffLensResponse,
  PaperAuthorsResponse,
} from '@/features/lens/model/diffAndTrajectoryTypes';
import { apiGetJson, apiGetJsonOptional, apiPostJson } from '@/shared/api/httpClient';

export function comparePaperLenses(
  request: DiffLensRequest,
  signal?: AbortSignal
): Promise<DiffLensResponse> {
  return apiPostJson<DiffLensResponse>('/api/v1/lenses/compare', request, signal);
}

export function fetchPaperAuthors(
  paperId: number,
  signal?: AbortSignal
): Promise<PaperAuthorsResponse> {
  return apiGetJson<PaperAuthorsResponse>(`/api/v1/papers/${paperId}/authors`, signal);
}

export function fetchAuthorTrajectoryOptional(
  authorId: string,
  signal?: AbortSignal
): Promise<AuthorTrajectoryResponse | null> {
  return apiGetJsonOptional<AuthorTrajectoryResponse>(
    `/api/v1/authors/${encodeURIComponent(authorId)}/trajectory?allowEmpty=true`,
    signal
  );
}

export function generateAuthorTrajectory(
  authorId: string,
  forceRefresh = false,
  signal?: AbortSignal
): Promise<AuthorTrajectoryResponse> {
  return apiPostJson<AuthorTrajectoryResponse>(
    `/api/v1/authors/${encodeURIComponent(authorId)}/trajectory/jobs`,
    { forceRefresh },
    signal
  );
}
