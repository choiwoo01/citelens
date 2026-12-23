/**
 * @citelens-id: CL-PPR-MDL-001
 * @citelens-feature: paper
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-MDL-001.md
 * @citelens-depends-on: none
 */
export type DomainProfile = 'CS_AI' | 'BIOMED_HEALTH' | 'GENERAL';

export type DocumentType =
  | 'RESEARCH_ARTICLE'
  | 'CONFERENCE_MAIN'
  | 'SURVEY_REVIEW'
  | 'WORKSHOP'
  | 'PREPRINT'
  | 'EXCLUDED_NOISE';

export type ReviewStatus =
  | 'VERIFIED_HIGH'
  | 'PEER_REVIEWED'
  | 'CONCERN_FLAGGED'
  | 'PREPRINT'
  | 'RETRACTED'
  | 'EXCLUDED_NOISE';

export type VenueTier = 'TOP_CONF' | 'TOP_JOURNAL' | 'OTHER_VENUE' | 'PREPRINT_ONLY';

export type PaperSortBy =
  | 'CITATION_COUNT'
  | 'INFLUENTIAL_CITATIONS'
  | 'CITATION_ACCELERATION'
  | 'PUBLISHED_DATE'
  | 'FWCI';

export interface PaperSummary {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number;
  readonly venueRaw: string | null;
  readonly venueTier: VenueTier;
  readonly domainProfile: DomainProfile;
  readonly documentType: DocumentType;
  readonly reviewStatus: ReviewStatus;
  readonly fwci: number | null;
  readonly citedByPercentile: number | null;
  readonly topics: readonly string[];
  readonly retractionReason: string | null;
  readonly categories: readonly string[];
  readonly hasCode: boolean;
  readonly primaryRepoUrl: string | null;
  readonly isOpenAccess: boolean;
  readonly citationCount: number;
  readonly influentialCitations: number;
  readonly citationAcceleration: number;
}

export type PaperSearchMode = 'LEXICAL' | 'HYBRID_RRF' | 'LEXICAL_FALLBACK';

export interface PaperSearchResponse {
  readonly items: readonly PaperSummary[];
  readonly nextCursor: string | null;
  readonly hasNext: boolean;
  readonly searchMode?: PaperSearchMode;
}

export interface AppliedFilterPreset {
  readonly applySeq: number;
  readonly presetType: string;
  readonly presetLabel: string;
  readonly query: string;
  readonly domainProfile: DomainProfile | '';
  readonly peerReviewedOnly: boolean;
  readonly venueTiers: readonly VenueTier[];
  readonly yearFrom: number | null;
  readonly yearTo: number | null;
  readonly minCitations: number | null;
  readonly categories: readonly string[];
  readonly hasCodeOnly: boolean;
  readonly sortBy: PaperSortBy;
}

export interface ActivePaperFilterSnapshot {
  readonly source: 'SEARCH' | 'PRESET';
  readonly label: string;
  readonly query: string;
  readonly domainProfile: DomainProfile | '';
  readonly peerReviewedOnly: boolean;
  readonly venueTiers: readonly VenueTier[];
  readonly yearFrom: number | null;
  readonly yearTo: number | null;
  readonly minCitations: number | null;
  readonly hasCodeOnly: boolean;
  readonly sortBy: PaperSortBy;
  readonly hybrid: boolean;
}
