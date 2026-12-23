/**
 * @citelens-id: CL-PPR-MDL-001
 * @citelens-feature: paper
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 논문 검색·요약 응답 및 정렬/학회 등급 도메인 타입 정의
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-MDL-001.md
 * @citelens-depends-on: none
 */
export type VenueTier = 'TOP_CONF' | 'TOP_JOURNAL' | 'OTHER_VENUE' | 'PREPRINT_ONLY';

export type PaperSortBy =
  | 'CITATION_COUNT'
  | 'INFLUENTIAL_CITATIONS'
  | 'CITATION_ACCELERATION'
  | 'PUBLISHED_DATE';

export interface PaperSummary {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number;
  readonly venueRaw: string | null;
  readonly venueTier: VenueTier;
  readonly categories: readonly string[];
  readonly hasCode: boolean;
  readonly primaryRepoUrl: string | null;
  readonly isOpenAccess: boolean;
  readonly citationCount: number;
  readonly influentialCitations: number;
  readonly citationAcceleration: number;
}

export interface PaperSearchResponse {
  readonly items: readonly PaperSummary[];
  readonly nextCursor: string | null;
  readonly hasNext: boolean;
}
