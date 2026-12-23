/**
 * @citelens-id: CL-LNS-CMP-001
 * @citelens-feature: lens
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 5축 저자 관점 카드·미분석 액션 카드·선택형 자동 분석·근거 검증/누락 배지 패널
 * @citelens-reqs: FR-401, FR-402, FR-502
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-CMP-001.md
 * @citelens-depends-on: CL-LNS-HOK-001, CL-LNS-MDL-001
 */
import { useEffect, useRef, useState } from 'react';
import { usePaperLens } from '@/features/lens/hooks/usePaperLens';
import type { LensAxisEntry, PaperLensResponse } from '@/features/lens/model/lensTypes';

const AXIS_LABELS: Readonly<Record<string, string>> = {
  FRAMING: '1. 문제 재정의 (FRAMING)',
  ASSUMPTIONS: '2. 핵심 전제·가정 (ASSUMPTIONS)',
  POSITIONING: '3. 대립각·포지셔닝 (POSITIONING)',
  TRADEOFFS: '4. 설계 선택·트레이드오프 (TRADEOFFS)',
  LIMITATIONS: '5. 자각한 한계·경계 (LIMITATIONS)',
};

function renderAxisBody(entry: LensAxisEntry): string {
  if (entry.status === 'OMITTED_UNVERIFIED') {
    return '원문 근거 매칭 임계치(90%) 미달로 응답에서 제외되었습니다.';
  }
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
  readonly onLensLoaded?: (lens: PaperLensResponse) => void;
  readonly isBookmarked?: boolean;
  readonly onToggleBookmark?: () => void;
  readonly onCopyMarkdown?: () => void;
}

export function PaperLensPanel({
  paperId,
  onLensLoaded,
  isBookmarked,
  onToggleBookmark,
  onCopyMarkdown,
}: PaperLensPanelProps) {
  const [autoAnalyze, setAutoAnalyze] = useState(false);
  const {
    lens,
    job,
    loading,
    analyzing,
    notYetAnalyzed,
    errorMessage,
    runAbstractAnalysis,
    runFullTextAnalysis,
  } = usePaperLens(paperId, autoAnalyze);
  const lastNotifiedRef = useRef<PaperLensResponse | null>(null);

  useEffect(() => {
    if (lens && onLensLoaded && lastNotifiedRef.current !== lens) {
      lastNotifiedRef.current = lens;
      onLensLoaded(lens);
    }
  }, [lens, onLensLoaded]);

  return (
    <section style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
        <h2 style={{ margin: 0 }}>저자 관점 5축 & 원문 근거 검증 (`FR-401` · `FR-402`)</h2>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: 12, color: '#57606a' }}>
          <input type="checkbox" checked={autoAnalyze} onChange={(e) => setAutoAnalyze(e.target.checked)} />
          미분석 논문 자동 초록 분석
        </label>
      </div>
      {paperId === null && <p>왼쪽 목록에서 논문을 선택하세요.</p>}
      {paperId !== null && (
        <>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap', margin: '12px 0' }}>
            <button type="button" onClick={() => void runFullTextAnalysis()} disabled={analyzing}>
              {analyzing ? '분석 진행 중...' : '본문 근거 검증 분석 (비동기)'}
            </button>
            <button type="button" onClick={() => void runAbstractAnalysis()} disabled={analyzing}>
              초록 빠른 분석
            </button>
            {onToggleBookmark && (
              <button type="button" onClick={onToggleBookmark}>
                {isBookmarked ? '★ 스크랩 해제' : '☆ 스크랩'}
              </button>
            )}
            {lens && onCopyMarkdown && (
              <button type="button" onClick={onCopyMarkdown}>관점 MD 복사</button>
            )}
            {job && (
              <span style={{ fontSize: 11, padding: '2px 8px', borderRadius: 12, background: '#fff8c5' }}>
                작업 {job.status} (retry {job.retryCount})
              </span>
            )}
            {lens && (
              <span style={{ fontSize: 12, padding: '2px 8px', borderRadius: 12, background: lens.sourceMode === 'FULL_TEXT_VERIFIED' ? '#dafbe1' : '#ddf4ff' }}>
                {lens.sourceMode} · {lens.modelName} · {lens.promptVersion}
              </span>
            )}
          </div>
          {loading && <p>관점 결과를 조회 중입니다...</p>}
          {!loading && !analyzing && !lens && notYetAnalyzed && !errorMessage && (
            <div style={{ border: '1px dashed #54aeff', background: '#f6f8fa', borderRadius: 6, padding: '0.85rem', display: 'grid', gap: 8 }}>
              <p style={{ margin: 0, fontSize: 13, color: '#24292f' }}>
                아직 이 논문의 5축 저자 관점이 추출되지 않았습니다. 아래 버튼으로 바로 분석을 실행하세요.
              </p>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <button type="button" onClick={() => void runAbstractAnalysis()} style={{ background: '#0969da', color: '#fff', border: 'none', borderRadius: 4, padding: '6px 12px', cursor: 'pointer', fontSize: 13 }}>
                  지금 초록 빠른 분석 실행
                </button>
                <button type="button" onClick={() => void runFullTextAnalysis()} style={{ padding: '6px 12px', cursor: 'pointer', fontSize: 13 }}>
                  본문 근거 검증 분석 실행
                </button>
              </div>
              <span style={{ fontSize: 11, color: '#57606a' }}>
                * 기본값은 크레딧 절약을 위해 수동 실행이며, 상단 &ldquo;미분석 논문 자동 초록 분석&rdquo;을 켜면 선택 즉시 자동 실행됩니다.
              </span>
            </div>
          )}
          {errorMessage && <p role="alert">{errorMessage}</p>}
          {lens && (
            <div style={{ display: 'grid', gap: 8 }}>
              {lens.omittedAxes.length > 0 && (
                <div role="status" style={{ fontSize: 12, padding: '6px 8px', borderRadius: 6, background: '#ffebe9', color: '#82071e' }}>
                  근거 미검증 제외 축: {lens.omittedAxes.join(', ')}
                </div>
              )}
              {Object.entries(lens.axes).map(([axisKey, entry]) => (
                <article key={axisKey} style={{ border: '1px solid #e1e4e8', borderRadius: 6, padding: '0.6rem' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                    <h3 style={{ margin: '0 0 4px 0', fontSize: 14 }}>{AXIS_LABELS[axisKey] ?? axisKey}</h3>
                    <span style={{ fontSize: 11, padding: '1px 6px', borderRadius: 10, background: entry.status === 'VERIFIED' ? '#dafbe1' : '#ffebe9' }}>
                      {entry.status}
                    </span>
                  </div>
                  <p style={{ margin: 0, fontSize: 13 }}>{renderAxisBody(entry)}</p>
                  {entry.evidence.length > 0 && (
                    <ul style={{ margin: '6px 0 0 0', paddingLeft: 16, fontSize: 11, color: '#57606a' }}>
                      {entry.evidence.map((ev) => (
                        <li key={`${axisKey}-${ev.sentenceId}`}>
                          [{ev.sentenceId}] {ev.sectionTitle} ({Math.round(ev.matchScore * 100)}%): &ldquo;{ev.verbatimQuote}&rdquo;
                        </li>
                      ))}
                    </ul>
                  )}
                </article>
              ))}
            </div>
          )}
        </>
      )}
    </section>
  );
}
