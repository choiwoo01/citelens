/**
 * @citelens-id: CL-LNS-API-001
 * @citelens-feature: lens
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 5축 저자 관점 조회·비동기 본문 분석 등록·초록 동기 분석·작업 폴링 클라이언트
 * @citelens-reqs: FR-401, FR-402, FR-502
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-API-001.md
 * @citelens-depends-on: CL-LNS-MDL-001, CL-SHR-API-001
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/lens, POST /api/v1/papers/{paperId}/lens/jobs, GET /api/v1/jobs/{jobId}
 */
import type { AnalysisJobResponse, PaperLensResponse } from '@/features/lens/model/lensTypes';
import { apiGetJson, apiGetJsonOptional, apiPostJson } from '@/shared/api/httpClient';

export function fetchPaperLens(paperId: number, signal?: AbortSignal): Promise<PaperLensResponse> {
  return apiGetJson<PaperLensResponse>(`/api/v1/papers/${paperId}/lens`, signal);
}

export function fetchPaperLensOptional(
  paperId: number,
  signal?: AbortSignal
): Promise<PaperLensResponse | null> {
  return apiGetJsonOptional<PaperLensResponse>(
    `/api/v1/papers/${paperId}/lens?allowEmpty=true`,
    signal
  );
}

export function triggerAbstractLens(
  paperId: number,
  signal?: AbortSignal
): Promise<AnalysisJobResponse> {
  return apiPostJson<AnalysisJobResponse>(
    `/api/v1/papers/${paperId}/lens/jobs`,
    { targetMode: 'ABSTRACT_FALLBACK' },
    signal
  );
}

export function triggerFullTextLens(
  paperId: number,
  signal?: AbortSignal
): Promise<AnalysisJobResponse> {
  return apiPostJson<AnalysisJobResponse>(
    `/api/v1/papers/${paperId}/lens/jobs`,
    { targetMode: 'FULL_TEXT' },
    signal
  );
}

export function fetchAnalysisJobStatus(
  jobId: string,
  signal?: AbortSignal
): Promise<AnalysisJobResponse> {
  return apiGetJson<AnalysisJobResponse>(`/api/v1/jobs/${jobId}`, signal);
}
