/**
 * @citelens-id: CL-PPR-API-001
 * @citelens-feature: paper
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 클라이언트
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-API-001.md
 * @citelens-depends-on: CL-PPR-MDL-001, CL-SHR-API-001
 * @citelens-endpoints: GET /api/v1/papers
 */
import type {
  DocumentType,
  DomainProfile,
  PaperSearchResponse,
  PaperSortBy,
  VenueTier,
} from '@/features/paper/model/paperTypes';
import { apiGetJson } from '@/shared/api/httpClient';

export interface PaperSearchParams {
  readonly query?: string;
  readonly domainProfile?: DomainProfile | '';
  readonly peerReviewedOnly?: boolean;
  readonly excludeRetracted?: boolean;
  readonly documentTypes?: readonly DocumentType[];
  readonly venueTiers?: readonly VenueTier[];
  readonly categories?: readonly string[];
  readonly yearFrom?: number | null;
  readonly yearTo?: number | null;
  readonly minCitations?: number | null;
  readonly minFwci?: number;
  readonly hasCode?: boolean;
  readonly sortBy: PaperSortBy;
  readonly cursor?: string | null;
  readonly limit?: number;
  readonly hybrid?: boolean;
}

export function searchPapers(
  params: PaperSearchParams,
  signal?: AbortSignal
): Promise<PaperSearchResponse> {
  const qs = new URLSearchParams();
  if (params.query && params.query.trim().length > 0) {
    qs.set('query', params.query.trim());
  }
  if (params.domainProfile) {
    qs.set('domainProfile', params.domainProfile);
  }
  if (params.peerReviewedOnly !== undefined) {
    qs.set('peerReviewedOnly', String(params.peerReviewedOnly));
  }
  if (params.excludeRetracted !== undefined) {
    qs.set('excludeRetracted', String(params.excludeRetracted));
  }
  if (params.documentTypes && params.documentTypes.length > 0) {
    qs.set('documentTypes', params.documentTypes.join(','));
  }
  if (params.venueTiers && params.venueTiers.length > 0) {
    qs.set('venueTiers', params.venueTiers.join(','));
  }
  if (params.categories && params.categories.length > 0) {
    qs.set('categories', params.categories.join(','));
  }
  if (params.yearFrom !== undefined && params.yearFrom !== null) {
    qs.set('yearFrom', String(params.yearFrom));
  }
  if (params.yearTo !== undefined && params.yearTo !== null) {
    qs.set('yearTo', String(params.yearTo));
  }
  if (params.minCitations !== undefined && params.minCitations !== null && params.minCitations > 0) {
    qs.set('minCitations', String(params.minCitations));
  }
  if (params.minFwci !== undefined) {
    qs.set('minFwci', String(params.minFwci));
  }
  if (params.hasCode === true) {
    qs.set('hasCode', 'true');
  }
  if (params.hybrid === true) {
    qs.set('hybrid', 'true');
  }
  qs.set('sortBy', params.sortBy);
  qs.set('limit', String(params.limit ?? 20));
  if (params.cursor) {
    qs.set('cursor', params.cursor);
  }
  return apiGetJson<PaperSearchResponse>(`/api/v1/papers?${qs.toString()}`, signal);
}
