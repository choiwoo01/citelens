/**
 * @citelens-id: CL-TRE-HOK-004
 * @citelens-feature: dependencytree
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 철회·우려 논문 하위 1~3홉 폭발 반경 조회 및 AbortController 정리 훅
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-HOK-004.md
 * @citelens-depends-on: CL-TRE-API-001, CL-TRE-MDL-001
 */
import { useEffect, useState } from 'react';
import { fetchRetractionImpact } from '@/features/dependencytree/api/treeApi';
import type { RetractionImpactResponse } from '@/features/dependencytree/model/treeTypes';

export function useRetractionImpact(paperId: number | null, hops = 3) {
  const [data, setData] = useState<RetractionImpactResponse | null>(null);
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

    fetchRetractionImpact(paperId, hops, controller.signal)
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
        setErrorMessage(err instanceof Error ? err.message : '영향 반경 리포트를 불러오지 못했습니다.');
        setLoading(false);
      });

    return () => controller.abort();
  }, [paperId, hops]);

  return { data, loading, errorMessage };
}
