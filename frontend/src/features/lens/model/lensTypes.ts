/**
 * @citelens-id: CL-LNS-MDL-001
 * @citelens-feature: lens
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 저자 관점 5축, 원문 문장 근거 검증(Evidence Jump 문맥·OA URL 포함), 작업 상태 타입
 * @citelens-reqs: FR-401, FR-402, FR-502, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-MDL-001.md
 * @citelens-depends-on: none
 */
export type LensSourceMode = 'FULL_TEXT_VERIFIED' | 'ABSTRACT_ONLY';

export type LensVerificationStatus = 'VERIFIED' | 'OMITTED_UNVERIFIED';

export type AnalysisJobStatus = 'PENDING' | 'PROCESSING' | 'DONE' | 'PARTIAL' | 'FAILED' | 'DLQ';

export interface AnalysisJobResponse {
  readonly jobId: string;
  readonly paperId: number;
  readonly targetMode: string;
  readonly schemaVersion: number;
  readonly promptVersion: string;
  readonly status: AnalysisJobStatus;
  readonly retryCount: number;
  readonly lastErrorCode: string | null;
  readonly lastErrorDetail?: string | null;
  readonly createdAt?: string;
  readonly updatedAt?: string;
}

export interface EvidenceSnippet {
  readonly sectionTitle: string;
  readonly sentenceId: string;
  readonly verbatimQuote: string;
  readonly matchScore: number;
  readonly contextBefore?: string | null;
  readonly contextAfter?: string | null;
  readonly oaSourceUrl?: string | null;
}

export interface LensAxisEntry {
  readonly status: LensVerificationStatus;
  readonly headline?: string;
  readonly detail?: string;
  readonly priorApproach?: string;
  readonly differentiation?: string;
  readonly gain?: string;
  readonly costOrConstraint?: string;
  readonly boundary?: string;
  readonly unsolvedPoint?: string;
  readonly evidence: readonly EvidenceSnippet[];
}

export interface PaperLensResponse {
  readonly paperId: number;
  readonly sourceMode: LensSourceMode;
  readonly schemaVersion: number;
  readonly promptVersion: string;
  readonly modelName: string;
  readonly axes: Readonly<Record<string, LensAxisEntry>>;
  readonly omittedAxes: readonly string[];
}
