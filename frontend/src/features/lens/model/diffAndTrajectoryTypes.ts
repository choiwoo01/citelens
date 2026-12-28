/**
 * @citelens-id: CL-LNS-MDL-002
 * @citelens-feature: lens
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: Diff Lens 5축 비교 매트릭스·종합 및 저자 관점 진화 궤적 OpenAPI 1:1 타입 정의
 * @citelens-reqs: FR-403, FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-MDL-002.md
 * @citelens-depends-on: CL-LNS-MDL-001, CL-PPR-MDL-001
 */
import type { EvidenceSnippet, LensSourceMode } from '@/features/lens/model/lensTypes';
import type { ReviewStatus } from '@/features/paper/model/paperTypes';

export type LensAxisName = 'FRAMING' | 'ASSUMPTIONS' | 'POSITIONING' | 'TRADEOFFS' | 'LIMITATIONS';

export interface DiffLensRequest {
  readonly paperIds: readonly number[];
  readonly includeSynthesis: boolean;
  readonly enqueueMissing: boolean;
}

export interface DiffPaperDescriptor {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number | null;
  readonly venueRaw: string | null;
  readonly reviewStatus: ReviewStatus;
  readonly lensAvailable: boolean;
  readonly sourceMode: LensSourceMode | null;
  readonly lensCreatedAt: string | null;
}

export interface DiffMatrixCell {
  readonly paperId: number;
  readonly available: boolean;
  readonly sourceMode: LensSourceMode | null;
  readonly status: 'VERIFIED' | 'OMITTED_UNVERIFIED' | 'MISSING';
  readonly headline: string | null;
  readonly detail: string | null;
  readonly evidence: readonly EvidenceSnippet[];
}

export interface DiffMatrixRow {
  readonly axis: LensAxisName;
  readonly cells: readonly DiffMatrixCell[];
}

export interface DiffEnqueuedJob {
  readonly paperId: number;
  readonly jobId: string;
  readonly status: string;
  readonly alreadyCompleted: boolean;
}

export interface DiffSynthesisItem {
  readonly axis: LensAxisName;
  readonly summary: string;
  readonly citedPaperIds: readonly number[];
}

export interface DiffSynthesis {
  readonly comparisonHash: string;
  readonly promptVersion: string;
  readonly schemaVersion: number;
  readonly modelName: string;
  readonly executiveSummary: string;
  readonly consensus: readonly DiffSynthesisItem[];
  readonly conflicts: readonly DiffSynthesisItem[];
  readonly researchGaps: readonly DiffSynthesisItem[];
  readonly cacheHit: boolean;
  readonly promptTokens: number;
  readonly completionTokens: number;
  readonly createdAt: string;
}

export interface DiffLensResponse {
  readonly comparisonHash: string;
  readonly papers: readonly DiffPaperDescriptor[];
  readonly matrix: readonly DiffMatrixRow[];
  readonly missingLensPaperIds: readonly number[];
  readonly skippedEnqueuePaperIds: readonly number[];
  readonly enqueuedJobs: readonly DiffEnqueuedJob[];
  readonly synthesis: DiffSynthesis | null;
}

export interface PaperAuthorItem {
  readonly openAlexAuthorId: string;
  readonly displayName: string;
  readonly orcid: string | null;
  readonly authorPosition: number;
  readonly corresponding: boolean;
  readonly peerReviewedPaperCount: number;
  readonly analyzedPaperCount: number;
}

export interface PaperAuthorsResponse {
  readonly paperId: number;
  readonly authors: readonly PaperAuthorItem[];
}

export interface AuthorProfile {
  readonly openAlexAuthorId: string;
  readonly displayName: string;
  readonly orcid: string | null;
  readonly peerReviewedPaperCount: number;
  readonly analyzedPaperCount: number;
}

export interface TrajectoryPaper {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number | null;
  readonly venueRaw: string | null;
  readonly citationCount: number;
  readonly sourceMode: LensSourceMode;
  readonly lensCreatedAt: string;
}

export interface TrajectoryEvidenceRef {
  readonly paperId: number;
  readonly sentenceId: string;
  readonly verbatimQuote: string;
  readonly verified: boolean;
}

export interface TrajectoryShift {
  readonly fromPaperId: number;
  readonly toPaperId: number;
  readonly axis: LensAxisName;
  readonly shiftSummary: string;
  readonly verificationStatus: 'VERIFIED' | 'OMITTED_UNVERIFIED';
  readonly evidenceRefs: readonly TrajectoryEvidenceRef[];
}

export interface AuthorTrajectoryResponse {
  readonly author: AuthorProfile;
  readonly promptVersion: string;
  readonly schemaVersion: number;
  readonly sourceFingerprint: string;
  readonly stale: boolean;
  readonly modelName: string;
  readonly overallEvolution: string;
  readonly papers: readonly TrajectoryPaper[];
  readonly shifts: readonly TrajectoryShift[];
  readonly omittedShiftCount: number;
  readonly promptTokens: number;
  readonly completionTokens: number;
  readonly createdAt: string;
}
