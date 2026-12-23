/**
 * @citelens-id: CL-LNS-MDL-001
 * @citelens-feature: lens
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 저자 관점 5축 및 원문 문장 근거 검증 응답 타입 정의
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-MDL-001.md
 * @citelens-depends-on: none
 */
export type LensSourceMode = 'FULL_TEXT_VERIFIED' | 'ABSTRACT_ONLY';

export type LensVerificationStatus = 'VERIFIED' | 'OMITTED_UNVERIFIED';

export interface EvidenceSnippet {
  readonly sectionTitle: string;
  readonly sentenceId: string;
  readonly verbatimQuote: string;
  readonly matchScore: number;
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
