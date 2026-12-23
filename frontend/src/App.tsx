/**
 * @citelens-id: CL-SHR-CMP-001
 * @citelens-feature: shared
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: CiteLens v1.0 초기 셸 및 백엔드 런타임 메타 상태 표시 컴포넌트
 * @citelens-reqs: NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CMP-001.md
 * @citelens-depends-on: CL-SHR-HOK-001
 */
import { useSystemMeta } from '@/shared/hooks/useSystemMeta';

export function App() {
  const { data, loading, errorMessage } = useSystemMeta();

  return (
    <main style={{ fontFamily: 'system-ui, sans-serif', maxWidth: 880, margin: '2rem auto', padding: '0 1rem' }}>
      <h1>CiteLens</h1>
      <p>논문 의존성 트리 및 저자 관점 5축 분석 플랫폼 (v1.0 스캐폴딩)</p>

      <section style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem', marginTop: '1rem' }}>
        <h2>백엔드 연결 상태</h2>
        {loading && <p>시스템 메타 정보를 조회 중입니다...</p>}
        {!loading && errorMessage && (
          <p role="alert">연결 대기 중: {errorMessage}</p>
        )}
        {!loading && data && (
          <dl>
            <dt>서비스</dt>
            <dd>{data.service}</dd>
            <dt>LLM 공급자 / 모델</dt>
            <dd>
              {data.llmProvider} ({data.filterModel} / {data.lensModel})
            </dd>
            <dt>프롬프트 / 스키마 버전</dt>
            <dd>
              {data.filterPromptVersion} / {data.lensPromptVersion} (v{data.lensSchemaVersion})
            </dd>
          </dl>
        )}
      </section>
    </main>
  );
}
