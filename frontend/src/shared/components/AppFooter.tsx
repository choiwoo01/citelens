/**
 * @citelens-id: CL-SHR-CMP-004
 * @citelens-feature: shared
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: Semantic Scholar 필수 출처 링크 및 다중 학술 메타데이터 출처 고지 푸터
 * @citelens-reqs: NFR-06, NFR-07
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CMP-004.md
 * @citelens-depends-on: none
 */
export function AppFooter() {
  return (
    <footer className="cl-footer" aria-label="학술 데이터 출처 고지">
      <p className="cl-footer-main">
        인용 문맥·입장 및 영향력 지표는{' '}
        <a
          href="https://www.semanticscholar.org/?utm_source=api"
          target="_blank"
          rel="noopener noreferrer"
          className="cl-footer-link"
        >
          Semantic Scholar
        </a>{' '}
        API 데이터를 기반으로 보강됩니다.
      </p>
      <p className="cl-meta">
        연동 출처: OpenAlex · Semantic Scholar · DBLP · Europe PMC · DOAJ · Retraction Watch · arXiv
      </p>
    </footer>
  );
}
