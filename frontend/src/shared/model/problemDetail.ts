/**
 * @citelens-id: CL-SHR-MDL-001
 * @citelens-feature: shared
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: RFC 7807 ProblemDetail 및 시스템 메타 공용 타입 정의
 * @citelens-reqs: SHARED, NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-MDL-001.md
 * @citelens-depends-on: none
 */
export interface ProblemDetail {
  readonly type: string;
  readonly title: string;
  readonly status: number;
  readonly detail: string;
  readonly errorCode: string;
  readonly traceId: string;
}

export interface SystemMeta {
  readonly service: string;
  readonly llmProvider: string;
  readonly filterModel: string;
  readonly lensModel: string;
  readonly lensSchemaVersion: number;
  readonly lensPromptVersion: string;
  readonly filterPromptVersion: string;
  readonly timestamp: string;
}
