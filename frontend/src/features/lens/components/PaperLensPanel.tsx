/**
 * @citelens-id: CL-LNS-CMP-001
 * @citelens-feature: lens
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 5축 저자 관점 카드·미분석 액션 카드·Evidence Jump 드로어 연동 패널
 * @citelens-reqs: FR-401, FR-402, FR-502, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-CMP-001.md
 * @citelens-depends-on: CL-LNS-CMP-002, CL-LNS-HOK-001, CL-LNS-MDL-001
 */
import { useCallback, useEffect, useRef, useState } from 'react';
import { EvidenceJumpDrawer } from '@/features/lens/components/EvidenceJumpDrawer';
import { usePaperLens } from '@/features/lens/hooks/usePaperLens';
import type { EvidenceSnippet, LensAxisEntry, PaperLensResponse } from '@/features/lens/model/lensTypes';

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
  return entry.headline ?? entry.differentiation ?? entry.gain ?? entry.boundary ?? entry.detail ?? '요약 없음';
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
  const [jumpTarget, setJumpTarget] = useState<{ readonly axisLabel: string; readonly evidence: EvidenceSnippet } | null>(null);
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
    setJumpTarget(null);
  }, [paperId]);

  const handleCloseDrawer = useCallback(() => {
    setJumpTarget(null);
  }, []);

  useEffect(() => {
    if (lens && onLensLoaded && lastNotifiedRef.current !== lens) {
      lastNotifiedRef.current = lens;
      onLensLoaded(lens);
    }
  }, [lens, onLensLoaded]);

  return (
    <section className="cl-card">
      <div className="cl-card-header">
        <h2>저자 관점 5축 &amp; 원문 근거 검증 (`FR-401` · `FR-402`)</h2>
        <label className="cl-check cl-meta">
          <input type="checkbox" checked={autoAnalyze} onChange={(e) => setAutoAnalyze(e.target.checked)} />
          미분석 논문 자동 초록 분석
        </label>
      </div>

      {paperId === null && <p className="cl-empty">왼쪽 목록 또는 프리셋에서 논문을 선택하세요.</p>}

      {paperId !== null && (
        <div style={{ display: 'grid', gap: 10 }}>
          <div className="cl-filter-row">
            <button type="button" className="cl-btn cl-btn-primary cl-btn-sm" onClick={() => void runFullTextAnalysis()} disabled={analyzing}>
              {analyzing ? '분석 진행 중...' : '본문 근거 검증 분석 (비동기)'}
            </button>
            <button type="button" className="cl-btn cl-btn-sm" onClick={() => void runAbstractAnalysis()} disabled={analyzing}>
              초록 빠른 분석
            </button>
            {onToggleBookmark && (
              <button type="button" className="cl-btn cl-btn-sm" onClick={onToggleBookmark}>
                {isBookmarked ? '★ 스크랩 해제' : '☆ 스크랩'}
              </button>
            )}
            {lens && onCopyMarkdown && (
              <button type="button" className="cl-btn cl-btn-sm" onClick={onCopyMarkdown}>관점 MD 복사</button>
            )}
            {job && <span className="cl-badge cl-badge-warn">작업 {job.status} (retry {job.retryCount})</span>}
            {lens && (
              <span className={`cl-badge ${lens.sourceMode === 'FULL_TEXT_VERIFIED' ? 'cl-badge-verified' : 'cl-badge-info'}`}>
                {lens.sourceMode} · {lens.modelName} · {lens.promptVersion}
              </span>
            )}
          </div>

          {(loading || analyzing) && <div className="cl-loading-bar" aria-hidden="true" />}
          {loading && <p className="cl-empty">관점 결과를 조회 중입니다...</p>}

          {!loading && !analyzing && !lens && notYetAnalyzed && !errorMessage && (
            <div style={{ border: '1px dashed #54aeff', background: '#f6faff', borderRadius: 8, padding: '0.9rem', display: 'grid', gap: 8 }}>
              <p style={{ margin: 0, fontSize: 13 }}>
                아직 이 논문의 5축 저자 관점이 추출되지 않았습니다. 아래 버튼으로 바로 분석을 실행하세요.
              </p>
              <div className="cl-filter-row">
                <button type="button" className="cl-btn cl-btn-primary cl-btn-sm" onClick={() => void runAbstractAnalysis()}>
                  지금 초록 빠른 분석 실행
                </button>
                <button type="button" className="cl-btn cl-btn-sm" onClick={() => void runFullTextAnalysis()}>
                  본문 근거 검증 분석 실행
                </button>
              </div>
              <span className="cl-meta">
                * 기본값은 크레딧 절약을 위해 수동 실행이며, 상단 &ldquo;미분석 논문 자동 초록 분석&rdquo;을 켜면 선택 즉시 자동 실행됩니다.
              </span>
            </div>
          )}

          {errorMessage && <p role="alert" className="cl-alert cl-alert-danger">{errorMessage}</p>}

          {lens && (
            <div style={{ display: 'grid', gap: 8 }}>
              {lens.omittedAxes.length > 0 && (
                <div role="status" className="cl-alert cl-alert-danger">
                  근거 미검증 제외 축: {lens.omittedAxes.join(', ')}
                </div>
              )}
              {Object.entries(lens.axes).map(([axisKey, entry]) => {
                const omitted = entry.status === 'OMITTED_UNVERIFIED';
                const axisLabel = AXIS_LABELS[axisKey] ?? axisKey;
                return (
                  <article key={axisKey} className={`cl-axis-card${omitted ? ' cl-axis-card-omitted' : ''}`}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6, marginBottom: 4 }}>
                      <h3 style={{ margin: 0, fontSize: 13.5 }}>{axisLabel}</h3>
                      <span className={`cl-badge ${omitted ? 'cl-badge-danger' : 'cl-badge-verified'}`}>
                        {entry.status}
                      </span>
                    </div>
                    <p style={{ margin: 0, fontSize: 13 }}>{renderAxisBody(entry)}</p>
                    {entry.evidence.length > 0 && (
                      <ul className="cl-quote-list">
                        {entry.evidence.map((ev) => (
                          <li key={`${axisKey}-${ev.sentenceId}`}>
                            <button
                              type="button"
                              className="cl-link-btn cl-quote-btn"
                              onClick={() => setJumpTarget({ axisLabel, evidence: ev })}
                            >
                              [{ev.sentenceId}] {ev.sectionTitle} ({Math.round(ev.matchScore * 100)}%): &ldquo;{ev.verbatimQuote}&rdquo;
                            </button>
                          </li>
                        ))}
                      </ul>
                    )}
                  </article>
                );
              })}
            </div>
          )}
        </div>
      )}

      <EvidenceJumpDrawer
        axisLabel={jumpTarget?.axisLabel ?? ''}
        evidence={jumpTarget?.evidence ?? null}
        onClose={handleCloseDrawer}
      />
    </section>
  );
}
