/**
 * @citelens-id: CL-FLT-MDL-001
 * @citelens-feature: filterassist
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 자연어 필터 추천 3종 프리셋·Dry-Run·자동 완화 이력 타입 정의
 * @citelens-reqs: FR-201, FR-202, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-MDL-001.md
 * @citelens-depends-on: CL-PPR-MDL-001
 */
import type { DomainProfile, PaperSortBy, PaperSummary, VenueTier } from '@/features/paper/model/paperTypes';

export type PresetType = 'FOUNDATIONAL_LINEAGE' | 'RECENT_MOMENTUM' | 'PRACTICAL_IMPLEMENTATION';

export type CountMode = 'EXACT' | 'CAPPED' | 'APPROXIMATE';

export interface FilterAssistRequest {
  readonly question: string;
  readonly domainProfile: DomainProfile;
  readonly peerReviewedOnly: boolean;
}

export interface RelaxationEvent {
  readonly step: number;
  readonly field: string;
  readonly before: string;
  readonly after: string;
  readonly reason: string;
}

export interface YearlyCount {
  readonly year: number;
  readonly count: number;
}

export interface FilterPresetCriteria {
  readonly presetType: PresetType;
  readonly keywords: readonly string[];
  readonly categories: readonly string[];
  readonly yearFrom: number | null;
  readonly yearTo: number | null;
  readonly venueTiers: readonly VenueTier[];
  readonly hasCode: boolean | null;
  readonly minCitations: number;
  readonly sortBy: PaperSortBy;
}

export interface FilterPresetPreview {
  readonly presetType: PresetType;
  readonly rationale: string;
  readonly criteria: FilterPresetCriteria;
  readonly estimatedCount: number;
  readonly excludedPreprintCount: number;
  readonly excludedRetractedCount: number;
  readonly countMode: CountMode;
  readonly cacheHit: boolean;
  readonly fallbackBroadened: boolean;
  readonly yearlyDistribution: readonly YearlyCount[];
  readonly samplePapers: readonly PaperSummary[];
  readonly relaxationHistory: readonly RelaxationEvent[];
}

export interface FilterAssistPreviewResponse {
  readonly degradedMode: boolean;
  readonly promptVersion: string;
  readonly presets: readonly FilterPresetPreview[];
}
