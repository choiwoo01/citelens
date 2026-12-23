/**
 * @citelens-id: CL-PPR-CMP-001
 * @citelens-feature: paper
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 분야 프로파일·동료심사 기본 ON 필터바·신뢰 등급 배지 목록 UI 패널
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-CMP-001.md
 * @citelens-depends-on: CL-PPR-HOK-001, CL-PPR-MDL-001
 */
import type { FormEvent } from 'react';
import { usePaperSearch } from '@/features/paper/hooks/usePaperSearch';
import type {
  DocumentType,
  DomainProfile,
  PaperSortBy,
  ReviewStatus,
  VenueTier,
} from '@/features/paper/model/paperTypes';

export interface PaperSearchPanelProps {
  readonly selectedPaperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
}

const REVIEW_BADGE: Readonly<Record<ReviewStatus, { readonly label: string; readonly bg: string }>> = {
  VERIFIED_HIGH: { label: '최상위 검증', bg: '#dafbe1' },
  PEER_REVIEWED: { label: '동료심사 통과', bg: '#ddf4ff' },
  CONCERN_FLAGGED: { label: '우려 표명', bg: '#fff8c5' },
  PREPRINT: { label: '프리프린트', bg: '#eaeef2' },
  RETRACTED: { label: '철회됨', bg: '#ffebe9' },
  EXCLUDED_NOISE: { label: '제외 문서', bg: '#eaeef2' },
};

export function PaperSearchPanel({ selectedPaperId, onSelectPaper }: PaperSearchPanelProps) {
  const s = usePaperSearch();

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void s.runSearch();
  };

  return (
    <section style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem' }}>
      <h2>논문 신뢰성 필터 검색 (`FR-101`)</h2>
      <form onSubmit={handleSubmit} style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 12 }}>
        <select
          aria-label="분야 프로파일"
          value={s.domainProfile}
          onChange={(e) => s.setDomainProfile(e.target.value as DomainProfile | '')}
        >
          <option value="CS_AI">CS / AI</option>
          <option value="BIOMED_HEALTH">의학 / 바이오 (확장)</option>
          <option value="">전 분야</option>
        </select>
        <input
          type="text"
          aria-label="키워드 검색"
          placeholder="키워드 (예: retrieval, attention)"
          value={s.query}
          onChange={(e) => s.setQuery(e.target.value)}
        />
        <select
          aria-label="문서 유형"
          value={s.documentType}
          onChange={(e) => s.setDocumentType(e.target.value as DocumentType | '')}
        >
          <option value="">전체 유형</option>
          <option value="RESEARCH_ARTICLE">연구 논문</option>
          <option value="CONFERENCE_MAIN">메인 학회</option>
          <option value="SURVEY_REVIEW">서베이/리뷰</option>
        </select>
        <select
          aria-label="학회 등급"
          value={s.venueTier}
          onChange={(e) => s.setVenueTier(e.target.value as VenueTier | '')}
        >
          <option value="">전체 등급</option>
          <option value="TOP_CONF">TOP_CONF</option>
          <option value="TOP_JOURNAL">TOP_JOURNAL</option>
          <option value="OTHER_VENUE">OTHER_VENUE</option>
          <option value="PREPRINT_ONLY">PREPRINT_ONLY</option>
        </select>
        <select
          aria-label="정렬 기준"
          value={s.sortBy}
          onChange={(e) => s.setSortBy(e.target.value as PaperSortBy)}
        >
          <option value="FWCI">FWCI순 (분야 정규화)</option>
          <option value="CITATION_ACCELERATION">가속도순</option>
          <option value="CITATION_COUNT">총 인용순</option>
          <option value="INFLUENTIAL_CITATIONS">영향력 인용순</option>
          <option value="PUBLISHED_DATE">최신순</option>
        </select>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <input
            type="checkbox"
            checked={s.peerReviewedOnly}
            onChange={(e) => s.setPeerReviewedOnly(e.target.checked)}
          />
          동료심사 논문만 보기
        </label>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <input
            type="checkbox"
            checked={s.hasCodeOnly}
            onChange={(e) => s.setHasCodeOnly(e.target.checked)}
          />
          코드 공개만
        </label>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <input
            type="checkbox"
            checked={s.hybrid}
            onChange={(e) => s.setHybrid(e.target.checked)}
          />
          의미 하이브리드 (RRF)
        </label>
        <button type="submit" disabled={s.loading}>
          {s.loading ? '검색 중...' : '검색'}
        </button>
      </form>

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
          return (
            <li
              key={paper.paperId}
              style={{
                border: selectedPaperId === paper.paperId ? '2px solid #0969da' : '1px solid #d8dee4',
                borderRadius: 6,
                padding: '0.6rem',
              }}
            >
              <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                <button
                  type="button"
                  onClick={() => onSelectPaper(paper.paperId)}
                  style={{ background: 'none', border: 'none', padding: 0, textAlign: 'left', cursor: 'pointer', fontWeight: 600 }}
                >
                  {paper.title}
                </button>
                <span style={{ fontSize: 11, padding: '1px 6px', borderRadius: 10, background: badge.bg }}>
                  {badge.label}
                </span>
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
