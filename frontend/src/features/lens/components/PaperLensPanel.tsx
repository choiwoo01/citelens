/**
 * @citelens-id: CL-LNS-CMP-001
 * @citelens-feature: lens
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 5축 저자 관점 카드 및 신뢰도 배지 표시 컴포넌트
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-CMP-001.md
 * @citelens-depends-on: CL-LNS-HOK-001, CL-LNS-MDL-001
 */
import { usePaperLens } from '@/features/lens/hooks/usePaperLens';
import type { LensAxisEntry } from '@/features/lens/model/lensTypes';

const AXIS_LABELS: Readonly<Record<string, string>> = {
  FRAMING: '1. 문제 재정의 (FRAMING)',
  ASSUMPTIONS: '2. 핵심 전제·가정 (ASSUMPTIONS)',
  POSITIONING: '3. 대립각·포지셔닝 (POSITIONING)',
  TRADEOFFS: '4. 설계 선택·트레이드오프 (TRADEOFFS)',
  LIMITATIONS: '5. 자각한 한계·경계 (LIMITATIONS)',
};

function renderAxisBody(entry: LensAxisEntry): string {
  return (
    entry.headline ??
    entry.differentiation ??
    entry.gain ??
    entry.boundary ??
    entry.detail ??
    '요약 없음'
  );
}

export interface PaperLensPanelProps {
  readonly paperId: number | null;
}

export function PaperLensPanel({ paperId }: PaperLensPanelProps) {
  const { lens, loading, analyzing, errorMessage, runAnalysis } = usePaperLens(paperId);

  return (
    <section style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem' }}>
      <h2>저자 관점 5축 분석 (`FR-401`)</h2>
      {paperId === null && <p>왼쪽 목록에서 논문을 선택하세요.</p>}
      {paperId !== null && (
        <>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
            <button type="button" onClick={() => void runAnalysis()} disabled={analyzing}>
              {analyzing ? '분석 중...' : '초록 관점 분석 실행'}
            </button>
            {lens && (
              <span style={{ fontSize: 12, padding: '2px 8px', borderRadius: 12, background: '#ddf4ff' }}>
                {lens.sourceMode} · {lens.modelName} · {lens.promptVersion}
              </span>
            )}
          </div>
          {loading && <p>관점 결과를 조회 중입니다...</p>}
          {errorMessage && <p role="alert">{errorMessage}</p>}
          {lens && (
            <div style={{ display: 'grid', gap: 8 }}>
              {Object.entries(lens.axes).map(([axisKey, entry]) => (
                <article key={axisKey} style={{ border: '1px solid #e1e4e8', borderRadius: 6, padding: '0.6rem' }}>
                  <h3 style={{ margin: '0 0 4px 0', fontSize: 14 }}>{AXIS_LABELS[axisKey] ?? axisKey}</h3>
                  <p style={{ margin: 0, fontSize: 13 }}>{renderAxisBody(entry)}</p>
                </article>
              ))}
            </div>
          )}
        </>
      )}
    </section>
  );
}
