/**
 * @citelens-id: CL-SHR-HOK-003
 * @citelens-feature: shared
 * @citelens-layer: hooks
 * @citelens-pattern: CustomHook
 * @citelens-role: URL 쿼리 파라미터(?paperId=) 기반 논문 딥링크 초기 파싱 및 동기화 훅
 * @citelens-reqs: NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-HOK-003.md
 * @citelens-depends-on: none
 */
import { useEffect, useState } from 'react';

function readInitialPaperId(): number | null {
  if (typeof window === 'undefined') {
    return null;
  }
  const raw = new URLSearchParams(window.location.search).get('paperId');
  if (!raw || !/^[1-9][0-9]*$/.test(raw.trim())) {
    return null;
  }
  const parsed = Number(raw.trim());
  return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : null;
}

export function useUrlDeepLink() {
  const [selectedPaperId, setSelectedPaperId] = useState<number | null>(() => readInitialPaperId());

  useEffect(() => {
    if (typeof window === 'undefined' || typeof window.history?.replaceState !== 'function') {
      return;
    }
    const url = new URL(window.location.href);
    if (selectedPaperId !== null && selectedPaperId > 0) {
      url.searchParams.set('paperId', String(selectedPaperId));
    } else {
      url.searchParams.delete('paperId');
    }
    const next = `${url.pathname}${url.search}${url.hash}`;
    const current = `${window.location.pathname}${window.location.search}${window.location.hash}`;
    if (next !== current) {
      window.history.replaceState(window.history.state, '', next);
    }
  }, [selectedPaperId]);

  return { selectedPaperId, setSelectedPaperId };
}
