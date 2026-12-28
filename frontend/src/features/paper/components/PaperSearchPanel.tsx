/**
 * @citelens-id: CL-PPR-CMP-001
 * @citelens-feature: paper
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 분야 프로파일·동료심사 기본 ON 필터바·신뢰 등급 배지·스크랩 목록 UI 패널
 * @citelens-reqs: FR-101, FR-201
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-CMP-001.md
 * @citelens-depends-on: CL-PPR-CMP-002, CL-PPR-HOK-001, CL-PPR-MDL-001
 */
import { PaperSearchFilters } from '@/features/paper/components/PaperSearchFilters';
import { usePaperSearch } from '@/features/paper/hooks/usePaperSearch';
import type {
  ActivePaperFilterSnapshot,
  AppliedFilterPreset,
  PaperSummary,
  ReviewStatus,
} from '@/features/paper/model/paperTypes';

export interface PaperSearchPanelProps {
  readonly selectedPaperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
  readonly appliedPreset?: AppliedFilterPreset | null;
  readonly onSelectPaperSummary?: (paper: PaperSummary, ctx: ActivePaperFilterSnapshot) => void;
  readonly isBookmarked?: (paperId: number) => boolean;
  readonly onToggleBookmark?: (paper: PaperSummary, ctx: ActivePaperFilterSnapshot) => void;
  readonly comparePaperIds?: readonly number[];
  readonly onToggleComparePaper?: (paper: PaperSummary) => void;
}

const REVIEW_BADGE: Readonly<Record<ReviewStatus, { readonly label: string; readonly cls: string }>> = {
  VERIFIED_HIGH: { label: '최상위 검증', cls: 'cl-badge-verified' },
  PEER_REVIEWED: { label: '동료심사 통과', cls: 'cl-badge-peer' },
  CONCERN_FLAGGED: { label: '우려 표명', cls: 'cl-badge-concern' },
  PREPRINT: { label: '프리프린트', cls: 'cl-badge-neutral' },
  RETRACTED: { label: '철회됨', cls: 'cl-badge-retracted' },
  EXCLUDED_NOISE: { label: '제외 문서', cls: 'cl-badge-neutral' },
};

export function PaperSearchPanel({
  selectedPaperId,
  onSelectPaper,
  appliedPreset,
  onSelectPaperSummary,
  isBookmarked,
  onToggleBookmark,
  comparePaperIds,
  onToggleComparePaper,
}: PaperSearchPanelProps) {
  const s = usePaperSearch(appliedPreset);

  return (
    <section id="paper-search-panel" className="cl-card">
      <div className="cl-card-header">
        <h2>논문 신뢰성 필터 검색 (`FR-101`)</h2>
        {s.items.length > 0 && <span className="cl-badge cl-badge-neutral">{s.items.length}편 표시</span>}
      </div>

      <PaperSearchFilters
        domainProfile={s.domainProfile}
        query={s.query}
        documentType={s.documentType}
        venueTiers={s.venueTiers}
        yearFrom={s.yearFrom}
        yearTo={s.yearTo}
        minCitations={s.minCitations}
        categories={s.categories}
        sortBy={s.sortBy}
        peerReviewedOnly={s.peerReviewedOnly}
        hasCodeOnly={s.hasCodeOnly}
        hybrid={s.hybrid}
        activePresetLabel={s.activePresetLabel}
        loading={s.loading}
        onDomainProfile={s.setDomainProfile}
        onQuery={s.setQuery}
        onDocumentType={s.setDocumentType}
        onVenueTier={s.setVenueTier}
        onYearFrom={s.setYearFrom}
        onYearTo={s.setYearTo}
        onMinCitations={s.setMinCitations}
        onSortBy={s.setSortBy}
        onPeerReviewedOnly={s.setPeerReviewedOnly}
        onHasCodeOnly={s.setHasCodeOnly}
        onHybrid={s.setHybrid}
        onClearPreset={s.clearPresetFilters}
        onSubmit={() => void s.runSearch()}
      />

      {s.loading && <div className="cl-loading-bar" style={{ marginBottom: 10 }} aria-hidden="true" />}

      {s.searchMode && s.searchMode !== 'LEXICAL' && (
        <div style={{ marginBottom: 8 }}>
          <span className={`cl-badge ${s.searchMode === 'HYBRID_RRF' ? 'cl-badge-info' : 'cl-badge-warn'}`}>
            {s.searchMode === 'HYBRID_RRF' ? '하이브리드 RRF' : '어휘 폴백'}
          </span>
        </div>
      )}

      {s.errorMessage && <p role="alert" className="cl-alert cl-alert-danger">{s.errorMessage}</p>}

      {!s.loading && s.items.length === 0 && !s.errorMessage && (
        <p className="cl-empty">조건을 입력하고 검색 버튼을 눌러 검증된 논문을 탐색하세요.</p>
      )}

      <ul className="cl-list">
        {s.items.map((paper) => {
          const badge = REVIEW_BADGE[paper.reviewStatus];
          const starred = isBookmarked ? isBookmarked(paper.paperId) : false;
          const selected = selectedPaperId === paper.paperId;
          const inCompare = comparePaperIds?.includes(paper.paperId) ?? false;
          const compareFull = !inCompare && (comparePaperIds?.length ?? 0) >= 5;
          return (
            <li key={paper.paperId} className={`cl-subcard${selected ? ' cl-subcard-selected' : ''}`}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6, alignItems: 'flex-start' }}>
                <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    className="cl-link-btn"
                    style={{ color: '#1f2328', fontSize: 13.5 }}
                    onClick={() => {
                      onSelectPaper(paper.paperId);
                      onSelectPaperSummary?.(paper, s.filterSnapshot);
                    }}
                  >
                    {paper.title}
                  </button>
                  <span className={`cl-badge ${badge.cls}`}>{badge.label}</span>
                </div>
                <div style={{ display: 'flex', gap: 4, alignItems: 'center' }}>
                  {onToggleComparePaper && (
                    <button
                      type="button"
                      className="cl-btn cl-btn-sm cl-btn-tab"
                      aria-label={inCompare ? `${paper.title} 비교에서 제거` : `${paper.title} 비교에 추가`}
                      aria-pressed={inCompare}
                      disabled={compareFull}
                      title={compareFull ? '최대 5편까지 비교할 수 있습니다' : undefined}
                      onClick={() => onToggleComparePaper(paper)}
                    >
                      {inCompare ? '비교 중' : '+ 비교'}
                    </button>
                  )}
                  {onToggleBookmark && (
                    <button
                      type="button"
                      className="cl-btn cl-btn-sm"
                      aria-label={starred ? '스크랩 해제' : '노트에 스크랩'}
                      onClick={() => onToggleBookmark(paper, s.filterSnapshot)}
                      style={{ border: 'none', background: 'transparent', fontSize: 16, padding: '0 4px', color: starred ? '#bf8700' : '#8c959f' }}
                    >
                      {starred ? '★' : '☆'}
                    </button>
                  )}
                </div>
              </div>
              <div className="cl-meta" style={{ marginTop: 4 }}>
                {paper.publishedYear} · {paper.venueTier} · {paper.documentType}
                {paper.fwci !== null ? ` · FWCI ${paper.fwci.toFixed(2)}` : ''}
                {` · 인용 ${paper.citationCount.toLocaleString()}`}
                {paper.hasCode ? ' · 코드 공개' : ''}
              </div>
            </li>
          );
        })}
      </ul>
      {s.hasNext && (
        <button type="button" className="cl-btn" onClick={() => void s.loadMore()} disabled={s.loading} style={{ marginTop: 12, width: '100%' }}>
          더 보기 (Keyset)
        </button>
      )}
    </section>
  );
}
