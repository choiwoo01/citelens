/**
 * @citelens-id: CL-TRE-HOK-003
 * @citelens-feature: dependencytree
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: Co-citation/Bibliographic Coupling 연관 논문 조회 및 AbortController 정리 훅
 * @citelens-reqs: FR-304, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-HOK-003.md
 * @citelens-depends-on: CL-TRE-API-001, CL-TRE-MDL-001
 */
import { useEffect, useState } from 'react';
import { fetchRelatedWorks } from '@/features/dependencytree/api/treeApi';
import type { RelatedWorksResponse } from '@/features/dependencytree/model/treeTypes';

export function useRelatedWorks(paperId: number | null, limit = 10) {
  const [data, setData] = useState<RelatedWorksResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (paperId === null) {
      setData(null);
      setLoading(false);
      setErrorMessage(null);
      return;
    }
    const controller = new AbortController();
    setData(null);
    setLoading(true);
    setErrorMessage(null);

    fetchRelatedWorks(paperId, limit, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) {
          return;
        }
        setData(res);
        setLoading(false);
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setErrorMessage(err instanceof Error ? err.message : '연관 논문을 불러오지 못했습니다.');
        setLoading(false);
      });

    return () => controller.abort();
  }, [paperId, limit]);

  return { data, loading, errorMessage };
}
