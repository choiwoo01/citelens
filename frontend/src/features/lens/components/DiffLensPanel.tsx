/**
 * @citelens-id: CL-LNS-CMP-003
 * @citelens-feature: lens
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 다중 논문(2~5편) 5축 비교 매트릭스·합의/상충/연구 공백 종합·Outbox 일괄 큐잉 패널
 * @citelens-reqs: FR-403
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-CMP-003.md
 * @citelens-depends-on: CL-LNS-HOK-002, CL-LNS-MDL-002
 */
import { useEffect, useMemo, useState } from 'react';
import { useDiffLens } from '@/features/lens/hooks/useDiffLens';
import type { DiffSynthesisItem } from '@/features/lens/model/diffAndTrajectoryTypes';

const AXIS_LABELS: Readonly<Record<string, string>> = {
  FRAMING: '1. 문제 재정의',
  ASSUMPTIONS: '2. 핵심 전제',
  POSITIONING: '3. 대립각',
  TRADEOFFS: '4. 트레이드오프',
  LIMITATIONS: '5. 자각 한계',
};

export interface DiffLensPanelProps {
  readonly compareItems: readonly { readonly paperId: number; readonly title: string }[];
  readonly selectedPaperId: number | null;
  readonly onAddCurrentPaper?: () => void;
  readonly onRemovePaper: (paperId: number) => void;
  readonly onClear: () => void;
  readonly onSelectPaper: (paperId: number) => void;
  readonly onResolveTitles?: (papers: readonly { readonly paperId: number; readonly title: string }[]) => void;
}

function SynthesisList({ title, items }: { readonly title: string; readonly items: readonly DiffSynthesisItem[] }) {
  return (
    <div className="cl-subcard">
      <h4 style={{ margin: '0 0 6px', fontSize: 13 }}>{title} ({items.length})</h4>
      {items.length === 0 ? (
        <p className="cl-meta" style={{ margin: 0 }}>식별된 항목이 없습니다.</p>
      ) : (
        <ul className="cl-quote-list" style={{ margin: 0 }}>
          {items.map((item, idx) => (
            <li key={`${item.axis}-${idx}`} className="cl-meta" style={{ color: 'var(--cl-text)' }}>
              <span className="cl-badge cl-badge-neutral">{item.axis}</span> {item.summary}{' '}
              <span className="cl-meta">(근거 ID: {item.citedPaperIds.join(', ')})</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export function DiffLensPanel({
  compareItems,
  selectedPaperId,
  onAddCurrentPaper,
  onRemovePaper,
  onClear,
  onSelectPaper,
  onResolveTitles,
}: DiffLensPanelProps) {
  const [lastAction, setLastAction] = useState<'matrix' | 'synthesis' | 'enqueue' | null>(null);
  const paperIds = useMemo(() => compareItems.map((p) => p.paperId), [compareItems]);
  const diff = useDiffLens(paperIds);
  const canAddCurrent =
    selectedPaperId !== null &&
    !paperIds.includes(selectedPaperId) &&
    paperIds.length < 5;

  useEffect(() => {
    if (diff.data && onResolveTitles) {
      onResolveTitles(diff.data.papers.map((p) => ({ paperId: p.paperId, title: p.title })));
    }
  }, [diff.data, onResolveTitles]);

  const newlyQueuedCount = diff.data?.enqueuedJobs.filter((j) => !j.alreadyCompleted).length ?? 0;
  const alreadyCompletedCount = diff.data ? diff.data.enqueuedJobs.length - newlyQueuedCount : 0;
  const skippedIds = diff.data?.skippedEnqueuePaperIds ?? [];
  const showEnqueueBanner =
    diff.data !== null &&
    (diff.data.enqueuedJobs.length > 0 ||
      skippedIds.length > 0 ||
      (lastAction === 'enqueue' && diff.data.missingLensPaperIds.length === 0));

  return (
    <section className="cl-card" aria-label="다중 논문 5축 비교 매트릭스">
      <div className="cl-card-header">
        <h2>다중 논문 5축 비교 매트릭스 · Diff Lens (`FR-403`)</h2>
        <span className="cl-badge cl-badge-neutral">{compareItems.length} / 5편 선택</span>
      </div>

      <div className="cl-filter-row" style={{ marginBottom: 10 }}>
        {compareItems.map((item) => (
          <span key={item.paperId} className="cl-chip">
            <button type="button" className="cl-link-btn" onClick={() => onSelectPaper(item.paperId)}>
              #{item.paperId} {item.title.slice(0, 32)}
            </button>
            <button
              type="button"
              className="cl-chip-remove"
              aria-label={`비교에서 제거 #${item.paperId}`}
              onClick={() => onRemovePaper(item.paperId)}
            >
              ×
            </button>
          </span>
        ))}
        {canAddCurrent && onAddCurrentPaper && (
          <button type="button" className="cl-btn cl-btn-sm" onClick={onAddCurrentPaper}>
            + 현재 논문 추가 (#{selectedPaperId})
          </button>
        )}
        {compareItems.length > 0 && (
          <button type="button" className="cl-btn cl-btn-sm" onClick={onClear}>
            비우기
          </button>
        )}
      </div>

      <div className="cl-filter-row" style={{ marginBottom: 10 }}>
        <button type="button" className="cl-btn cl-btn-primary cl-btn-sm" disabled={diff.loading || paperIds.length < 2} onClick={() => { setLastAction('matrix'); void diff.runMatrix(); }}>
          5축 매트릭스 비교 (0-LLM)
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={diff.loading || paperIds.length < 2} onClick={() => { setLastAction('synthesis'); void diff.runSynthesis(); }}>
          합의·상충·연구 공백 종합
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={diff.loading || paperIds.length < 2} onClick={() => { setLastAction('enqueue'); void diff.enqueueMissing(); }}>
          미분석 논문 일괄 큐잉
        </button>
      </div>

      {diff.loading && <div className="cl-loading-bar" aria-hidden="true" />}
      {diff.errorMessage && <p role="alert" className="cl-alert cl-alert-danger">{diff.errorMessage}</p>}
      {!diff.data && !diff.loading && !diff.errorMessage && (
        <p className="cl-empty">검색 목록의 &ldquo;+ 비교&rdquo; 버튼으로 2~5편을 담고 5축 매트릭스를 비교하세요.</p>
      )}

      {diff.data && (
        <div style={{ display: 'grid', gap: 12 }}>
          {showEnqueueBanner && (
            <p role="status" className="cl-alert cl-alert-info" style={{ margin: 0 }}>
              {newlyQueuedCount > 0 && `미분석 논문 ${newlyQueuedCount}건이 비동기 분석 큐에 등록되었습니다. `}
              {alreadyCompletedCount > 0 && `이미 분석 완료된 논문 ${alreadyCompletedCount}건이 포함되었습니다. `}
              {skippedIds.length > 0 && `큐잉 제외 논문(프리프린트 등): ${skippedIds.join(', ')}.`}
              {newlyQueuedCount === 0 && alreadyCompletedCount === 0 && skippedIds.length === 0 && '모든 선택 논문의 5축 관점이 이미 분석되어 큐잉할 항목이 없습니다.'}
            </p>
          )}
          <div className="cl-table-wrap">
            <table className="cl-diff-table">
              <thead>
                <tr>
                  <th>관점 축</th>
                  {diff.data.papers.map((p) => (
                    <th key={p.paperId}>
                      <div>#{p.paperId} {p.title}</div>
                      <span className="cl-meta">
                        {p.publishedYear ?? '-'} · {p.lensAvailable ? p.sourceMode : '미분석'}
                      </span>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {diff.data.matrix.map((row) => (
                  <tr key={row.axis}>
                    <th scope="row">{AXIS_LABELS[row.axis] ?? row.axis}</th>
                    {row.cells.map((cell) => (
                      <td key={`${row.axis}-${cell.paperId}`}>
                        {!cell.available ? (
                          <span className="cl-meta">미분석 (Outbox 큐잉 필요)</span>
                        ) : cell.status === 'OMITTED_UNVERIFIED' ? (
                          <span className="cl-badge cl-badge-danger">미검증 제외</span>
                        ) : (
                          <div>
                            <div style={{ fontWeight: 600, fontSize: 12.5 }}>{cell.headline ?? '-'}</div>
                            {cell.detail && <div className="cl-meta">{cell.detail}</div>}
                            {cell.evidence.length > 0 && (
                              <div className="cl-meta">근거 {cell.evidence.length}건</div>
                            )}
                          </div>
                        )}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {diff.data.synthesis && (
            <div style={{ display: 'grid', gap: 8 }}>
              <div className="cl-card-header" style={{ marginBottom: 0 }}>
                <h3 style={{ margin: 0, fontSize: 14 }}>종합 분석 (합의 · 상충 · 연구 공백)</h3>
                <span className={`cl-badge ${diff.data.synthesis.cacheHit ? 'cl-badge-hit' : 'cl-badge-info'}`}>
                  {diff.data.synthesis.cacheHit ? 'SHA-256 캐시 HIT' : '신규 생성'} · {diff.data.synthesis.modelName}
                </span>
              </div>
              <p className="cl-subcard" style={{ margin: 0, fontSize: 13 }}>{diff.data.synthesis.executiveSummary}</p>
              <div className="cl-synthesis-grid">
                <SynthesisList title="합의점" items={diff.data.synthesis.consensus} />
                <SynthesisList title="상충점" items={diff.data.synthesis.conflicts} />
                <SynthesisList title="연구 공백" items={diff.data.synthesis.researchGaps} />
              </div>
            </div>
          )}
        </div>
      )}
    </section>
  );
}
