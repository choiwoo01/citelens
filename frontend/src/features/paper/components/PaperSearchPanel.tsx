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
}

const REVIEW_BADGE: Readonly<Record<ReviewStatus, { readonly label: string; readonly bg: string }>> = {
  VERIFIED_HIGH: { label: '최상위 검증', bg: '#dafbe1' },
  PEER_REVIEWED: { label: '동료심사 통과', bg: '#ddf4ff' },
  CONCERN_FLAGGED: { label: '우려 표명', bg: '#fff8c5' },
  PREPRINT: { label: '프리프린트', bg: '#eaeef2' },
  RETRACTED: { label: '철회됨', bg: '#ffebe9' },
  EXCLUDED_NOISE: { label: '제외 문서', bg: '#eaeef2' },
};

export function PaperSearchPanel({
  selectedPaperId,
  onSelectPaper,
  appliedPreset,
  onSelectPaperSummary,
  isBookmarked,
  onToggleBookmark,
}: PaperSearchPanelProps) {
  const s = usePaperSearch(appliedPreset);

  return (
    <section id="paper-search-panel" style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem' }}>
      <h2>논문 신뢰성 필터 검색 (`FR-101`)</h2>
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

      {s.searchMode && s.searchMode !== 'LEXICAL' && (
        <p style={{ margin: '0 0 8px', fontSize: 12 }}>
          <span
            style={{
              padding: '2px 8px',
              borderRadius: 10,
              background: s.searchMode === 'HYBRID_RRF' ? '#ddf4ff' : '#fff8c5',
            }}
          >
            {s.searchMode === 'HYBRID_RRF' ? '하이브리드 RRF' : '어휘 폴백'}
          </span>
        </p>
      )}

      {s.errorMessage && <p role="alert">{s.errorMessage}</p>}
      <ul style={{ listStyle: 'none', padding: 0, margin: 0, display: 'grid', gap: 8 }}>
        {s.items.map((paper) => {
          const badge = REVIEW_BADGE[paper.reviewStatus];
          const starred = isBookmarked ? isBookmarked(paper.paperId) : false;
          return (
            <li
              key={paper.paperId}
              style={{
                border: selectedPaperId === paper.paperId ? '2px solid #0969da' : '1px solid #d8dee4',
                borderRadius: 6,
                padding: '0.6rem',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6, alignItems: 'flex-start' }}>
                <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    onClick={() => {
                      onSelectPaper(paper.paperId);
                      onSelectPaperSummary?.(paper, s.filterSnapshot);
                    }}
                    style={{ background: 'none', border: 'none', padding: 0, textAlign: 'left', cursor: 'pointer', fontWeight: 600 }}
                  >
                    {paper.title}
                  </button>
                  <span style={{ fontSize: 11, padding: '1px 6px', borderRadius: 10, background: badge.bg }}>
                    {badge.label}
                  </span>
                </div>
                {onToggleBookmark && (
                  <button
                    type="button"
                    aria-label={starred ? '스크랩 해제' : '노트에 스크랩'}
                    onClick={() => onToggleBookmark(paper, s.filterSnapshot)}
                    style={{ background: 'none', border: 'none', cursor: 'pointer', fontSize: 16, padding: '0 4px', color: starred ? '#bf8700' : '#8c959f' }}
                  >
                    {starred ? '★' : '☆'}
                  </button>
                )}
              </div>
              <div style={{ fontSize: 12, color: '#57606a' }}>
                {paper.publishedYear} · {paper.venueTier} · {paper.documentType}
                {paper.fwci !== null ? ` · FWCI ${paper.fwci.toFixed(2)}` : ''}
                {` · 인용 ${paper.citationCount}`}
                {paper.hasCode ? ' · 코드 공개' : ''}
              </div>
            </li>
          );
        })}
      </ul>
      {s.hasNext && (
        <button type="button" onClick={() => void s.loadMore()} disabled={s.loading} style={{ marginTop: 12 }}>
          더 보기 (Keyset)
        </button>
      )}
    </section>
  );
}
