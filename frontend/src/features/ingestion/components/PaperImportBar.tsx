/**
 * @citelens-id: CL-ING-CMP-001
 * @citelens-feature: ingestion
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 실시간 DOI/arXiv/OpenAlex 논문 유입 입력 바 및 SSRF 차단·결과 배너 컴포넌트
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-CMP-001.md
 * @citelens-depends-on: CL-ING-HOK-001
 */
import type { FormEvent } from 'react';
import { usePaperImport } from '@/features/ingestion/hooks/usePaperImport';

export interface PaperImportBarProps {
  readonly onSelectPaper: (paperId: number) => void;
}

export function PaperImportBar({ onSelectPaper }: PaperImportBarProps) {
  const imp = usePaperImport();
  const importResult = imp.result;

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void imp.submitImport();
  };

  return (
    <section className="cl-card cl-import-bar" aria-label="실시간 논문 유입">
      <div className="cl-card-header">
        <h2>실시간 논문 유입 (`FR-103` · SSRF 방어)</h2>
        <span className="cl-meta">DOI · arXiv · OpenAlex ID · HTTPS(doi.org / dx.doi.org / arxiv.org / export.arxiv.org / api.openalex.org)</span>
      </div>

      <form className="cl-filter-row" onSubmit={handleSubmit}>
        <label htmlFor="paper-import-input" className="cl-sr-only">
          논문 식별자 입력
        </label>
        <input
          id="paper-import-input"
          type="text"
          className="cl-input"
          style={{ flex: '1 1 280px' }}
          maxLength={512}
          placeholder="예: 10.1038/s41586-021-03819-2 또는 2501.00001 또는 https://arxiv.org/abs/1706.03762"
          value={imp.identifier}
          onChange={(e) => imp.setIdentifier(e.target.value)}
          disabled={imp.loading}
        />
        <label className="cl-check cl-meta">
          <input
            type="checkbox"
            checked={imp.generateEmbedding}
            onChange={(e) => imp.setGenerateEmbedding(e.target.checked)}
            disabled={imp.loading}
          />
          임베딩 즉시 생성
        </label>
        <button type="submit" className="cl-btn cl-btn-primary cl-btn-sm" disabled={imp.loading}>
          {imp.loading ? '유입 중...' : '논문 가져오기'}
        </button>
      </form>

      {imp.errorMessage && (
        <p role="alert" className="cl-alert cl-alert-danger" style={{ marginTop: 8, marginBottom: 0 }}>
          {imp.errorCode === 'SSRF_BLOCKED' ? '[보안 정책 차단] ' : ''}
          {imp.errorMessage}
        </p>
      )}

      {importResult && (
        <div role="status" className="cl-import-result">
          <div>
            <span className={`cl-badge ${importResult.created ? 'cl-badge-verified' : 'cl-badge-info'}`}>
              {importResult.created ? '신규 적재 (201)' : '기존 논문 재사용 (200)'}
            </span>{' '}
            <strong>{importResult.title}</strong>
            <div className="cl-meta" style={{ marginTop: 2 }}>
              {importResult.identifierType}: {importResult.normalizedIdentifier}
              {importResult.publishedYear !== null ? ` · ${importResult.publishedYear}` : ''}
              {` · ${importResult.reviewStatus} · 저자 ${importResult.authorsCount}명`}
              {` · 임베딩 ${importResult.embeddingGenerated ? '생성됨' : '미생성'}`}
            </div>
          </div>
          <div className="cl-filter-row">
            <button
              type="button"
              className="cl-btn cl-btn-primary cl-btn-sm"
              onClick={() => onSelectPaper(importResult.paperId)}
            >
              선택하여 보기
            </button>
            <button type="button" className="cl-btn cl-btn-sm" onClick={imp.clearResult}>
              닫기
            </button>
          </div>
        </div>
      )}
    </section>
  );
}
