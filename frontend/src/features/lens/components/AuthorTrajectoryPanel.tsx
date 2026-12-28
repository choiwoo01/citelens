/**
 * @citelens-id: CL-LNS-CMP-004
 * @citelens-feature: lens
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 저자 선택·연대기 타임라인·검증 근거 패널
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-CMP-004.md
 * @citelens-depends-on: CL-LNS-HOK-003
 */
import { useState, type FormEvent } from 'react';
import { useAuthorTrajectory } from '@/features/lens/hooks/useAuthorTrajectory';

export interface AuthorTrajectoryPanelProps {
  readonly paperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
}

export function AuthorTrajectoryPanel({ paperId, onSelectPaper }: AuthorTrajectoryPanelProps) {
  const [manualAuthorId, setManualAuthorId] = useState('');
  const [manualError, setManualError] = useState<string | null>(null);
  const t = useAuthorTrajectory(paperId);

  const handleManualLookup = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const trimmed = manualAuthorId.trim();
    if (!trimmed) {
      setManualError('OpenAlex Author ID를 입력하세요 (예: A123456).');
      return;
    }
    setManualError(null);
    t.selectAuthor(trimmed);
  };

  return (
    <section className="cl-card" aria-label="저자 관점 진화 궤적">
      <div className="cl-card-header">
        <h2>저자 관점 진화 궤적 · AUTHOR_TRAJECTORY (`FR-404`)</h2>
        <form className="cl-filter-row" onSubmit={handleManualLookup}>
          <label htmlFor="manual-author-id" className="cl-sr-only">
            OpenAlex Author ID 입력
          </label>
          <input
            id="manual-author-id"
            type="text"
            className="cl-input"
            style={{ width: 170 }}
            placeholder="OpenAlex ID (예: A123456)"
            value={manualAuthorId}
            onChange={(e) => {
              setManualAuthorId(e.target.value);
              if (manualError) setManualError(null);
            }}
          />
          <button type="submit" className="cl-btn cl-btn-sm">
            저자 조회
          </button>
        </form>
      </div>

      {paperId === null && !t.selectedAuthorId && (
        <p className="cl-empty">논문을 선택하거나 OpenAlex Author ID를 입력해 연대기 관점 변화를 조회하세요.</p>
      )}

      {paperId !== null && !t.loadingAuthors && t.authors.length === 0 && !t.selectedAuthorId && !t.errorMessage && (
        <p className="cl-empty">이 논문에 등록된 저자 정보가 없습니다. 위 입력란에 OpenAlex Author ID를 직접 입력해 조회하세요.</p>
      )}

      {t.authors.length > 0 && (
        <div className="cl-filter-row" style={{ marginBottom: 10 }}>
          {t.authors.map((a) => (
            <button
              key={a.openAlexAuthorId}
              type="button"
              className="cl-btn cl-btn-sm cl-btn-tab"
              aria-pressed={t.selectedAuthorId === a.openAlexAuthorId}
              onClick={() => t.selectAuthor(a.openAlexAuthorId)}
            >
              {a.displayName} ({a.analyzedPaperCount}/{a.peerReviewedPaperCount})
            </button>
          ))}
        </div>
      )}

      {(t.loadingAuthors || t.loadingTrajectory || t.generating) && (
        <div className="cl-loading-bar" aria-hidden="true" />
      )}
      {(manualError || t.errorMessage) && (
        <p role="alert" className="cl-alert cl-alert-danger">{manualError ?? t.errorMessage}</p>
      )}

      {t.selectedAuthorId && !t.loadingTrajectory && !t.trajectory && t.notYetGenerated && (
        <div className="cl-subcard" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
          <span className="cl-meta">
            저자 <strong>{t.selectedAuthorId}</strong>의 관점 진화 궤적이 아직 생성되지 않았습니다(동료심사 분석 논문 2~6편 필요).
          </span>
          <button type="button" className="cl-btn cl-btn-primary cl-btn-sm" disabled={t.generating} onClick={() => void t.runGenerate(false)}>
            궤적 생성
          </button>
        </div>
      )}

      {t.trajectory && (
        <div style={{ display: 'grid', gap: 10 }}>
          <div className="cl-filter-row" style={{ justifyContent: 'space-between' }}>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
              <strong>{t.trajectory.author.displayName}</strong>
              <span className="cl-badge cl-badge-neutral">{t.trajectory.author.openAlexAuthorId}</span>
              {t.trajectory.stale && <span className="cl-badge cl-badge-warn">갱신 필요 (Stale)</span>}
              {t.trajectory.omittedShiftCount > 0 && (
                <span className="cl-badge cl-badge-danger">미검증 제외 {t.trajectory.omittedShiftCount}건</span>
              )}
            </div>
            <button type="button" className="cl-btn cl-btn-sm" disabled={t.generating} onClick={() => void t.runGenerate(true)}>
              궤적 갱신
            </button>
          </div>

          <p className="cl-subcard" style={{ margin: 0, fontSize: 13 }}>{t.trajectory.overallEvolution}</p>

          <div className="cl-filter-row">
            {t.trajectory.papers.map((p) => (
              <button key={p.paperId} type="button" className="cl-chip cl-link-btn" onClick={() => onSelectPaper(p.paperId)}>
                {p.publishedYear ?? '-'} · #{p.paperId} {p.title.slice(0, 28)} ({p.sourceMode === 'FULL_TEXT_VERIFIED' ? '본문' : '초록'})
              </button>
            ))}
          </div>

          <ol className="cl-list">
            {t.trajectory.shifts.map((shift, idx) => {
              const omitted = shift.verificationStatus === 'OMITTED_UNVERIFIED';
              return (
                <li key={`${shift.fromPaperId}-${shift.toPaperId}-${shift.axis}-${idx}`} className={`cl-axis-card${omitted ? ' cl-axis-card-omitted' : ''}`}>
                  <div className="cl-filter-row" style={{ justifyContent: 'space-between', marginBottom: 4 }}>
                    <span style={{ fontSize: 13, fontWeight: 600 }}>
                      #{shift.fromPaperId} → #{shift.toPaperId} · {shift.axis}
                    </span>
                    <span className={`cl-badge ${omitted ? 'cl-badge-danger' : 'cl-badge-verified'}`}>
                      {shift.verificationStatus}
                    </span>
                  </div>
                  <p style={{ margin: 0, fontSize: 13 }}>{shift.shiftSummary}</p>
                  {shift.evidenceRefs.length > 0 && (
                    <ul className="cl-quote-list">
                      {shift.evidenceRefs.map((ref) => (
                        <li key={`${ref.paperId}-${ref.sentenceId}`} className="cl-meta">
                          [#{ref.paperId} · {ref.sentenceId}] &ldquo;{ref.verbatimQuote}&rdquo;
                        </li>
                      ))}
                    </ul>
                  )}
                </li>
              );
            })}
          </ol>
        </div>
      )}
    </section>
  );
}
