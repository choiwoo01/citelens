/**
 * @citelens-id: CL-TRE-CMP-006
 * @citelens-feature: dependencytree
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 기준 논문의 하위 1~3홉 인용 폭발 반경(Blast Radius) 분석 패널
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CMP-006.md
 * @citelens-depends-on: CL-TRE-HOK-004
 */
import { useState } from 'react';
import { useRetractionImpact } from '@/features/dependencytree/hooks/useRetractionImpact';

export interface RetractionImpactPanelProps {
  readonly paperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
}

export function RetractionImpactPanel({ paperId, onSelectPaper }: RetractionImpactPanelProps) {
  const [hops, setHops] = useState(3);
  const { data, loading, errorMessage } = useRetractionImpact(paperId, hops);

  return (
    <section className="cl-card" aria-label="철회 영향 반경 분석">
      <div className="cl-card-header">
        <h2>하위 인용 영향 반경 분석 — Retraction Blast Radius (`FR-304`)</h2>
        <label className="cl-check cl-meta">
          반경 깊이
          <select className="cl-select" aria-label="영향 반경 깊이" value={hops} onChange={(e) => setHops(Number(e.target.value))}>
            <option value={1}>1홉</option>
            <option value={2}>2홉</option>
            <option value={3}>3홉</option>
          </select>
        </label>
      </div>

      {paperId === null && <p className="cl-empty">논문을 선택하면 하위 인용 파급 범위를 집계합니다.</p>}
      {paperId !== null && loading && <div className="cl-loading-bar" aria-hidden="true" />}
      {errorMessage && <p role="alert" className="cl-alert cl-alert-danger">{errorMessage}</p>}

      {data && !loading && (
        <div style={{ display: 'grid', gap: 8 }}>
          <div className="cl-filter-row">
            <span className={`cl-badge ${data.seedReviewStatus === 'RETRACTED' ? 'cl-badge-danger' : 'cl-badge-neutral'}`}>
              기준: {data.seedReviewStatus}
            </span>
            <span className="cl-badge cl-badge-neutral">영향 논문 {data.totalImpactedPapers}편</span>
            <span className={`cl-badge ${data.criticalMethodOrResultCount > 0 ? 'cl-badge-danger' : 'cl-badge-verified'}`}>
              핵심 의존(METHOD/RESULT) {data.criticalMethodOrResultCount}편
            </span>
            {Object.entries(data.countsByHop).map(([hop, count]) => (
              <span key={hop} className="cl-badge cl-badge-info">
                {hop}홉 {count}편
              </span>
            ))}
          </div>

          {data.retractionReason && (
            <div role="alert" className="cl-alert cl-alert-danger">
              철회 사유: {data.retractionReason}
              {data.retractionNoticeDoi ? ` (Notice DOI: ${data.retractionNoticeDoi})` : ''}
            </div>
          )}
          {data.truncated && (
            <div role="status" className="cl-alert cl-alert-warn">
              안전 상한(100편 또는 조회 타임아웃)으로 결과가 절삭되었습니다.
            </div>
          )}

          {data.impactedPapers.length === 0 ? (
            <p className="cl-empty">
              {data.truncated
                ? '조회 상한/타임아웃으로 인해 하위 논문을 불러오지 못했습니다.'
                : '감지된 하위 인용 논문이 없습니다.'}
            </p>
          ) : (
            <ul className="cl-list" style={{ maxHeight: 240, overflowY: 'auto' }}>
              {data.impactedPapers.map((item) => (
                <li key={item.paperId} className="cl-subcard" style={{ padding: '0.5rem 0.7rem' }}>
                  <div className="cl-filter-row" style={{ justifyContent: 'space-between' }}>
                    <button type="button" className="cl-link-btn" style={{ fontSize: 12.5 }} onClick={() => onSelectPaper(item.paperId)}>
                      {item.title}
                    </button>
                    <div className="cl-filter-row">
                      <span className="cl-badge cl-badge-neutral">{item.hop}홉</span>
                      <span className="cl-badge cl-badge-info">{item.intentType}</span>
                      <span className={`cl-badge ${item.citationStance === 'CONTRASTING' ? 'cl-badge-warn' : 'cl-badge-neutral'}`}>
                        {item.citationStance}
                      </span>
                      {item.criticalDependency && <span className="cl-badge cl-badge-danger">핵심 의존</span>}
                    </div>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </section>
  );
}
