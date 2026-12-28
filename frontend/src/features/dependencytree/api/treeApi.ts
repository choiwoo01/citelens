/**
 * @citelens-id: CL-TRE-API-001
 * @citelens-feature: dependencytree
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 의존성 트리 DAG·연관 논문·철회 폭발 반경 조회 REST 클라이언트
 * @citelens-reqs: FR-301, FR-302, FR-303, FR-304, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-API-001.md
 * @citelens-depends-on: CL-SHR-API-001, CL-TRE-MDL-001
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/dependency-tree, GET /api/v1/papers/{paperId}/related-works, GET /api/v1/papers/{paperId}/retraction-impact
 */
import type {
  DependencyTreeResponse,
  RelatedWorksResponse,
  RetractionImpactResponse,
  TreeDirection,
} from '@/features/dependencytree/model/treeTypes';
import { apiGetJson } from '@/shared/api/httpClient';

export function fetchDependencyTree(
  paperId: number,
  hops = 3,
  maxNodes = 30,
  direction: TreeDirection = 'BACKWARD',
  signal?: AbortSignal
): Promise<DependencyTreeResponse> {
  const params = new URLSearchParams({
    hops: String(hops),
    maxNodes: String(maxNodes),
    direction,
  });
  return apiGetJson<DependencyTreeResponse>(
    `/api/v1/papers/${paperId}/dependency-tree?${params.toString()}`,
    signal
  );
}

export function fetchRelatedWorks(
  paperId: number,
  limit = 10,
  signal?: AbortSignal
): Promise<RelatedWorksResponse> {
  const params = new URLSearchParams({ limit: String(limit) });
  return apiGetJson<RelatedWorksResponse>(
    `/api/v1/papers/${paperId}/related-works?${params.toString()}`,
    signal
  );
}

export function fetchRetractionImpact(
  paperId: number,
  hops = 3,
  signal?: AbortSignal
): Promise<RetractionImpactResponse> {
  const params = new URLSearchParams({ hops: String(hops) });
  return apiGetJson<RetractionImpactResponse>(
    `/api/v1/papers/${paperId}/retraction-impact?${params.toString()}`,
    signal
  );
}
