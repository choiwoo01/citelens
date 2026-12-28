/**
 * @citelens-id: CL-SHR-CMP-003
 * @citelens-feature: shared
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: CiteLens v2.3 상단 브랜드 헤더 및 백엔드 런타임 메타 상태 카드
 * @citelens-reqs: NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CMP-003.md
 * @citelens-depends-on: CL-SHR-MDL-001
 */
import type { SystemMeta } from '@/shared/model/problemDetail';

export interface AppHeaderProps {
  readonly data: SystemMeta | null;
  readonly loading: boolean;
  readonly errorMessage: string | null;
}

export function AppHeader({ data, loading, errorMessage }: AppHeaderProps) {
  return (
    <header className="cl-header">
      <div className="cl-brand">
        <h1>
          CiteLens <span className="cl-brand-pill">v2.3</span>
        </h1>
        <p>동료심사 검증 논문 의존성 트리 · Diff Lens 5축 비교 · 저자 관점 궤적 · 실시간 DOI/arXiv 유입 워크벤치</p>
      </div>

      <section className="cl-status-card" aria-label="백엔드 연결 상태">
        <h2>백엔드 연결 상태</h2>
        {loading && <p style={{ margin: 0 }}>시스템 메타 정보를 조회 중입니다...</p>}
        {!loading && errorMessage && (
          <p role="alert" className="cl-alert cl-alert-danger" style={{ color: '#82071e' }}>
            연결 대기 중: {errorMessage}
          </p>
        )}
        {!loading && data && (
          <dl>
            <dt>서비스</dt>
            <dd>{data.service}</dd>
            <dt>LLM 모델</dt>
            <dd>
              {data.llmProvider} ({data.filterModel} / {data.lensModel})
            </dd>
            <dt>프롬프트</dt>
            <dd>
              {data.filterPromptVersion} / {data.lensPromptVersion} (v{data.lensSchemaVersion})
            </dd>
          </dl>
        )}
      </section>
    </header>
  );
}
