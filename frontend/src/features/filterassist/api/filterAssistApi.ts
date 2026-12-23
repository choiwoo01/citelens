/**
 * @citelens-id: CL-FLT-API-001
 * @citelens-feature: filterassist
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 POST API 클라이언트
 * @citelens-reqs: FR-201, FR-202, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-API-001.md
 * @citelens-depends-on: CL-FLT-MDL-001, CL-SHR-API-001
 * @citelens-endpoints: POST /api/v1/filter-assist/preview
 */
import type {
  FilterAssistPreviewResponse,
  FilterAssistRequest,
} from '@/features/filterassist/model/filterAssistTypes';
import { apiPostJson } from '@/shared/api/httpClient';

export function previewFilterPresets(
  request: FilterAssistRequest,
  signal?: AbortSignal
): Promise<FilterAssistPreviewResponse> {
  return apiPostJson<FilterAssistPreviewResponse>('/api/v1/filter-assist/preview', request, signal);
}
