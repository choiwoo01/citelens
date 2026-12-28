/**
 * @citelens-id: CL-ING-MDL-001
 * @citelens-feature: ingestion
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 실시간 DOI/arXiv/OpenAlex 논문 Import 요청·응답 타입 정의
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-MDL-001.md
 * @citelens-depends-on: CL-PPR-MDL-001
 */
import type {
  DocumentType,
  DomainProfile,
  ReviewStatus,
  VenueTier,
} from '@/features/paper/model/paperTypes';

export type ImportIdentifierType = 'DOI' | 'ARXIV' | 'OPENALEX';

export interface PaperImportRequest {
  readonly identifier: string;
  readonly generateEmbedding: boolean;
}

export interface PaperImportResponse {
  readonly paperId: number;
  readonly created: boolean;
  readonly identifierType: ImportIdentifierType;
  readonly normalizedIdentifier: string;
  readonly title: string;
  readonly publishedYear: number | null;
  readonly venueTier: VenueTier;
  readonly domainProfile: DomainProfile;
  readonly documentType: DocumentType;
  readonly reviewStatus: ReviewStatus;
  readonly citationCount: number;
  readonly authorsCount: number;
  readonly embeddingGenerated: boolean;
}
