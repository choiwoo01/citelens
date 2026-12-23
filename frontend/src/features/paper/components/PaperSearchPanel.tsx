/**
 * @citelens-id: CL-PPR-CMP-001
 * @citelens-feature: paper
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 고급 필터 검색바·논문 목록·Keyset 더보기 UI 패널
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-CMP-001.md
 * @citelens-depends-on: CL-PPR-HOK-001, CL-PPR-MDL-001
 */
import type { FormEvent } from 'react';
import { usePaperSearch } from '@/features/paper/hooks/usePaperSearch';
import type { PaperSortBy, VenueTier } from '@/features/paper/model/paperTypes';

export interface PaperSearchPanelProps {
  readonly selectedPaperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
}

export function PaperSearchPanel({ selectedPaperId, onSelectPaper }: PaperSearchPanelProps) {
  const s = usePaperSearch();

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void s.runSearch();
  };

  return (
    <section style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem' }}>
      <h2>논문 고급 필터 검색 (`FR-101`)</h2>
      <form onSubmit={handleSubmit} style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 12 }}>
        <input
          type="text"
          aria-label="키워드 검색"
          placeholder="키워드 (예: retrieval, attention)"
          value={s.query}
          onChange={(e) => s.setQuery(e.target.value)}
        />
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
          <option value="CITATION_ACCELERATION">가속도순</option>
          <option value="CITATION_COUNT">총 인용순</option>
          <option value="INFLUENTIAL_CITATIONS">영향력 인용순</option>
          <option value="PUBLISHED_DATE">최신순</option>
        </select>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <input
            type="checkbox"
            checked={s.hasCodeOnly}
            onChange={(e) => s.setHasCodeOnly(e.target.checked)}
          />
          코드 공개만
        </label>
        <button type="submit" disabled={s.loading}>
          {s.loading ? '검색 중...' : '검색'}
        </button>
      </form>

      {s.errorMessage && <p role="alert">{s.errorMessage}</p>}
      <ul style={{ listStyle: 'none', padding: 0, margin: 0, display: 'grid', gap: 8 }}>
        {s.items.map((paper) => (
          <li
            key={paper.paperId}
            style={{
              border: selectedPaperId === paper.paperId ? '2px solid #0969da' : '1px solid #d8dee4',
              borderRadius: 6,
              padding: '0.6rem',
            }}
          >
            <button
              type="button"
              onClick={() => onSelectPaper(paper.paperId)}
              style={{ background: 'none', border: 'none', padding: 0, textAlign: 'left', cursor: 'pointer', fontWeight: 600 }}
            >
              {paper.title}
            </button>
            <div style={{ fontSize: 12, color: '#57606a' }}>
              {paper.publishedYear} · {paper.venueTier} · 인용 {paper.citationCount}
              {paper.hasCode ? ' · 코드 공개' : ''}
            </div>
          </li>
        ))}
      </ul>
      {s.hasNext && (
        <button type="button" onClick={() => void s.loadMore()} disabled={s.loading} style={{ marginTop: 12 }}>
          더 보기 (Keyset)
        </button>
      )}
    </section>
  );
}
