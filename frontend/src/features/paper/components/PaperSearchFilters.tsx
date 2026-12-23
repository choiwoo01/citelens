/**
 * @citelens-id: CL-PPR-CMP-002
 * @citelens-feature: paper
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: FR-101 고급 필터 입력 폼 및 적용된 프리셋 요약 배지 바
 * @citelens-reqs: FR-101, FR-201
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-CMP-002.md
 * @citelens-depends-on: CL-PPR-MDL-001
 */
import type { FormEvent } from 'react';
import type { DocumentType, DomainProfile, PaperSortBy, VenueTier } from '@/features/paper/model/paperTypes';

export interface PaperSearchFiltersProps {
  readonly domainProfile: DomainProfile | '';
  readonly query: string;
  readonly documentType: DocumentType | '';
  readonly venueTiers: readonly VenueTier[];
  readonly yearFrom: string;
  readonly yearTo: string;
  readonly minCitations: string;
  readonly categories: readonly string[];
  readonly sortBy: PaperSortBy;
  readonly peerReviewedOnly: boolean;
  readonly hasCodeOnly: boolean;
  readonly hybrid: boolean;
  readonly activePresetLabel: string | null;
  readonly loading: boolean;
  readonly onDomainProfile: (v: DomainProfile | '') => void;
  readonly onQuery: (v: string) => void;
  readonly onDocumentType: (v: DocumentType | '') => void;
  readonly onVenueTier: (v: VenueTier | '') => void;
  readonly onYearFrom: (v: string) => void;
  readonly onYearTo: (v: string) => void;
  readonly onMinCitations: (v: string) => void;
  readonly onSortBy: (v: PaperSortBy) => void;
  readonly onPeerReviewedOnly: (v: boolean) => void;
  readonly onHasCodeOnly: (v: boolean) => void;
  readonly onHybrid: (v: boolean) => void;
  readonly onClearPreset: () => void;
  readonly onSubmit: () => void;
}

export function PaperSearchFilters(p: PaperSearchFiltersProps) {
  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    p.onSubmit();
  };
  const selectedVenue = p.venueTiers.length === 1 ? p.venueTiers[0] : '';

  return (
    <>
      {p.activePresetLabel && (
        <div
          role="status"
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 8,
            flexWrap: 'wrap',
            padding: '6px 10px',
            marginBottom: 10,
            borderRadius: 6,
            background: '#ddf4ff',
            border: '1px solid #54aeff',
            fontSize: 12,
          }}
        >
          <span>
            적용된 프리셋: <strong>{p.activePresetLabel}</strong>
            {p.venueTiers.length > 0 ? ` · 등급 ${p.venueTiers.join('/')}` : ''}
            {p.yearFrom || p.yearTo ? ` · 연도 ${p.yearFrom || '*'}~${p.yearTo || '*'}` : ''}
            {p.minCitations ? ` · 인용 ≥${p.minCitations}` : ''}
            {p.categories.length > 0 ? ` · 분류 ${p.categories.join(',')}` : ''}
          </span>
          <button type="button" onClick={p.onClearPreset} style={{ fontSize: 11, padding: '2px 8px' }}>
            프리셋 해제
          </button>
        </div>
      )}

      <form onSubmit={handleSubmit} style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 12 }}>
        <select
          aria-label="분야 프로파일"
          value={p.domainProfile}
          onChange={(e) => p.onDomainProfile(e.target.value as DomainProfile | '')}
        >
          <option value="CS_AI">CS / AI</option>
          <option value="BIOMED_HEALTH">의학 / 바이오 (확장)</option>
          <option value="">전 분야</option>
        </select>
        <input
          type="text"
          aria-label="키워드 검색"
          placeholder="키워드 (예: retrieval, attention)"
          value={p.query}
          onChange={(e) => p.onQuery(e.target.value)}
        />
        <select
          aria-label="문서 유형"
          value={p.documentType}
          onChange={(e) => p.onDocumentType(e.target.value as DocumentType | '')}
        >
          <option value="">전체 유형</option>
          <option value="RESEARCH_ARTICLE">연구 논문</option>
          <option value="CONFERENCE_MAIN">메인 학회</option>
          <option value="SURVEY_REVIEW">서베이/리뷰</option>
        </select>
        <select
          aria-label="학회 등급"
          value={selectedVenue}
          onChange={(e) => p.onVenueTier(e.target.value as VenueTier | '')}
        >
          <option value="">전체 등급{p.venueTiers.length > 1 ? ` (다중 ${p.venueTiers.length})` : ''}</option>
          <option value="TOP_CONF">TOP_CONF</option>
          <option value="TOP_JOURNAL">TOP_JOURNAL</option>
          <option value="OTHER_VENUE">OTHER_VENUE</option>
          <option value="PREPRINT_ONLY">PREPRINT_ONLY</option>
        </select>
        <input
          type="number"
          aria-label="연도 시작"
          placeholder="시작 연도"
          value={p.yearFrom}
          onChange={(e) => p.onYearFrom(e.target.value)}
          style={{ width: 88 }}
        />
        <input
          type="number"
          aria-label="연도 끝"
          placeholder="끝 연도"
          value={p.yearTo}
          onChange={(e) => p.onYearTo(e.target.value)}
          style={{ width: 88 }}
        />
        <input
          type="number"
          aria-label="최소 인용"
          placeholder="최소 인용"
          value={p.minCitations}
          onChange={(e) => p.onMinCitations(e.target.value)}
          style={{ width: 88 }}
        />
        <select
          aria-label="정렬 기준"
          value={p.sortBy}
          onChange={(e) => p.onSortBy(e.target.value as PaperSortBy)}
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
            checked={p.peerReviewedOnly}
            onChange={(e) => p.onPeerReviewedOnly(e.target.checked)}
          />
          동료심사 논문만 보기
        </label>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <input
            type="checkbox"
            checked={p.hasCodeOnly}
            onChange={(e) => p.onHasCodeOnly(e.target.checked)}
          />
          코드 공개만
        </label>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <input
            type="checkbox"
            checked={p.hybrid}
            onChange={(e) => p.onHybrid(e.target.checked)}
          />
          의미 하이브리드 (RRF)
        </label>
        <button type="submit" disabled={p.loading}>
          {p.loading ? '검색 중...' : '검색'}
        </button>
      </form>
    </>
  );
}
