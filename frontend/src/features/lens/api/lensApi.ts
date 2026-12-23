/**
 * @citelens-id: CL-LNS-API-001
 * @citelens-feature: lens
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 5축 저자 관점 조회 및 초록 기반 분석 실행 REST 클라이언트
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-API-001.md
 * @citelens-depends-on: CL-LNS-MDL-001, CL-SHR-API-001
 * @citelens-endpoints: GET /api/v1/papers/${paperId}/lens, POST /api/v1/papers/${paperId}/lens/jobs
 */
import type { PaperLensResponse } from '@/features/lens/model/lensTypes';
import { apiGetJson, apiPostJson } from '@/shared/api/httpClient';

export interface AnalysisJobReceipt {
  readonly jobId: string;
  readonly paperId: number;
  readonly targetMode: string;
  readonly schemaVersion: number;
  readonly promptVersion: string;
  readonly status: string;
}

export function fetchPaperLens(paperId: number, signal?: AbortSignal): Promise<PaperLensResponse> {
  return apiGetJson<PaperLensResponse>(`/api/v1/papers/${paperId}/lens`, signal);
}

export function triggerAbstractLens(
  paperId: number,
  signal?: AbortSignal
): Promise<AnalysisJobReceipt> {
  return apiPostJson<AnalysisJobReceipt>(
    `/api/v1/papers/${paperId}/lens/jobs`,
    { targetMode: 'ABSTRACT_FALLBACK' },
    signal
  );
}
