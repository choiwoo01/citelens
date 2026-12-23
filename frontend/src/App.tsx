/**
 * @citelens-id: CL-SHR-CMP-001
 * @citelens-feature: shared
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: CiteLens v1.1 통합 셸(메타 + 필터 추천 + 검색 + 의존성 트리 + 5축 관점)
 * @citelens-reqs: NFR-06, FR-101, FR-201, FR-301, FR-401
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CMP-001.md
 * @citelens-depends-on: CL-SHR-HOK-001, CL-FLT-CMP-001, CL-PPR-CMP-001, CL-TRE-CMP-001, CL-LNS-CMP-001
 */
import { useState } from 'react';
import { DependencyTreePanel } from '@/features/dependencytree/components/DependencyTreePanel';
import { FilterAssistPanel } from '@/features/filterassist/components/FilterAssistPanel';
import { PaperLensPanel } from '@/features/lens/components/PaperLensPanel';
import { PaperSearchPanel } from '@/features/paper/components/PaperSearchPanel';
import { useSystemMeta } from '@/shared/hooks/useSystemMeta';

export function App() {
  const { data, loading, errorMessage } = useSystemMeta();
  const [selectedPaperId, setSelectedPaperId] = useState<number | null>(null);

  return (
    <main style={{ fontFamily: 'system-ui, sans-serif', maxWidth: 1200, margin: '2rem auto', padding: '0 1rem' }}>
      <h1>CiteLens</h1>
      <p>논문 의존성 트리 및 저자 관점 5축 분석 플랫폼 (v1.2)</p>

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

      <FilterAssistPanel onSelectPaper={setSelectedPaperId} />

      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16, marginTop: 16 }}>
        <PaperSearchPanel selectedPaperId={selectedPaperId} onSelectPaper={setSelectedPaperId} />
        <PaperLensPanel paperId={selectedPaperId} />
      </div>

      <DependencyTreePanel paperId={selectedPaperId} onSelectPaper={setSelectedPaperId} />
    </main>
  );
}
