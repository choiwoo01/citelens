/**
 * @citelens-id: CL-PPR-API-001
 * @citelens-feature: paper
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 고급 필터 및 Keyset 페이징 논문 검색 REST 클라이언트
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-API-001.md
 * @citelens-depends-on: CL-PPR-MDL-001, CL-SHR-API-001
 * @citelens-endpoints: GET /api/v1/papers
 */
import type { PaperSearchResponse, PaperSortBy, VenueTier } from '@/features/paper/model/paperTypes';
import { apiGetJson } from '@/shared/api/httpClient';

export interface PaperSearchParams {
  readonly query?: string;
  readonly venueTiers?: readonly VenueTier[];
  readonly hasCode?: boolean;
  readonly sortBy: PaperSortBy;
  readonly cursor?: string | null;
  readonly limit?: number;
}

export function searchPapers(
  params: PaperSearchParams,
  signal?: AbortSignal
): Promise<PaperSearchResponse> {
  const qs = new URLSearchParams();
  if (params.query && params.query.trim().length > 0) {
    qs.set('query', params.query.trim());
  }
  if (params.venueTiers && params.venueTiers.length > 0) {
    qs.set('venueTiers', params.venueTiers.join(','));
  }
  if (params.hasCode === true) {
    qs.set('hasCode', 'true');
  }
  qs.set('sortBy', params.sortBy);
  qs.set('limit', String(params.limit ?? 20));
  if (params.cursor) {
    qs.set('cursor', params.cursor);
  }
  return apiGetJson<PaperSearchResponse>(`/api/v1/papers?${qs.toString()}`, signal);
}
