/**
 * @citelens-id: CL-TRE-CMP-005
 * @citelens-feature: dependencytree
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 패널
 * @citelens-reqs: FR-304, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CMP-005.md
 * @citelens-depends-on: CL-TRE-HOK-003, CL-TRE-MDL-001
 */
import { useRelatedWorks } from '@/features/dependencytree/hooks/useRelatedWorks';
import type { RelatedWorkItem } from '@/features/dependencytree/model/treeTypes';

export interface RelatedWorksPanelProps {
  readonly paperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
}

function RelatedList({
  title,
  subtitle,
  items,
  timedOut,
  onSelectPaper,
}: {
  readonly title: string;
  readonly subtitle: string;
  readonly items: readonly RelatedWorkItem[];
  readonly timedOut: boolean;
  readonly onSelectPaper: (paperId: number) => void;
}) {
  return (
    <div className="cl-subcard" style={{ display: 'grid', gap: 6, alignContent: 'start' }}>
      <div>
        <h3 style={{ margin: 0, fontSize: 13.5 }}>{title}</h3>
        <span className="cl-meta">{subtitle}</span>
      </div>
      {items.length === 0 ? (
        <p className="cl-empty">
          {timedOut ? '타임아웃 강등으로 목록이 생략되었습니다.' : '연관 후보 논문이 없습니다.'}
        </p>
      ) : (
        <ul className="cl-list">
          {items.map((item) => (
            <li key={item.paperId} style={{ fontSize: 12.5 }}>
              <button type="button" className="cl-link-btn" onClick={() => onSelectPaper(item.paperId)}>
                {item.title}
              </button>
              <div className="cl-meta">
                {item.publishedYear} · {item.venueTier} · 공유 인용 {item.sharedCitationCount}건 · 피인용{' '}
                {item.citationCount}
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export function RelatedWorksPanel({ paperId, onSelectPaper }: RelatedWorksPanelProps) {
  const { data, loading, errorMessage } = useRelatedWorks(paperId, 10);

  return (
    <section className="cl-card" aria-label="연관 논문 추천">
      <div className="cl-card-header">
        <h2>연관 논문 추천 — Prior &amp; Derivative Works (`FR-304`)</h2>
        {data && (
          <div className="cl-filter-row">
            <span className={`cl-badge ${data.cacheHit ? 'cl-badge-hit' : 'cl-badge-info'}`}>
              {data.cacheHit ? 'Redis 캐시 HIT' : 'DB 집계'}
            </span>
          </div>
        )}
      </div>
      {paperId === null && <p className="cl-empty">논문을 선택하면 공통 인용 기반 연관 논문을 추천합니다.</p>}
      {paperId !== null && loading && <div className="cl-loading-bar" aria-hidden="true" />}
      {errorMessage && <p role="alert" className="cl-alert cl-alert-danger">{errorMessage}</p>}
      {data && !loading && (
        <div style={{ display: 'grid', gap: 10 }}>
          {data.timedOutFallback && (
            <div role="status" className="cl-alert cl-alert-warn">
              연관 논문 집계가 400ms 제한을 초과해 안전 강등 응답을 반환했습니다(캐시 미저장).
            </div>
          )}
          <div className="cl-two-col-grid">
            <RelatedList
              title="Prior Works (Co-citation)"
              subtitle="동일 후속 논문들이 함께 인용한 선행 핵심 연구"
              items={data.priorWorks}
              timedOut={data.timedOutFallback}
              onSelectPaper={onSelectPaper}
            />
            <RelatedList
              title="Derivative Works (Bibliographic Coupling)"
              subtitle="유사한 참고문헌을 공유하는 병렬·파생 연구"
              items={data.derivativeWorks}
              timedOut={data.timedOutFallback}
              onSelectPaper={onSelectPaper}
            />
          </div>
        </div>
      )}
    </section>
  );
}
