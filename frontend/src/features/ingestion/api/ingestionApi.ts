/**
 * @citelens-id: CL-ING-API-001
 * @citelens-feature: ingestion
 * @citelens-layer: api
 * @citelens-pattern: ApiClient
 * @citelens-role: 실시간 DOI/arXiv/OpenAlex 논문 Import REST API 클라이언트
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-API-001.md
 * @citelens-depends-on: CL-ING-MDL-001, CL-SHR-API-001
 * @citelens-endpoints: POST /api/v1/papers/import
 */
import type {
  PaperImportRequest,
  PaperImportResponse,
} from '@/features/ingestion/model/ingestionTypes';
import { apiPostJson } from '@/shared/api/httpClient';

export function importPaperByIdentifier(
  request: PaperImportRequest,
  signal?: AbortSignal
): Promise<PaperImportResponse> {
  return apiPostJson<PaperImportResponse>('/api/v1/papers/import', request, signal);
}
