/**
 * @citelens-id: CL-TRE-API-001
 * @citelens-feature: dependencytree
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 선행/후속 의존성 트리 DAG 및 오염 경고 조회 REST 클라이언트
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-API-001.md
 * @citelens-depends-on: CL-SHR-API-001, CL-TRE-MDL-001
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/dependency-tree
 */
import type { DependencyTreeResponse, TreeDirection } from '@/features/dependencytree/model/treeTypes';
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
