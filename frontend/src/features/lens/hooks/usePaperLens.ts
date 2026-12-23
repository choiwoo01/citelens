/**
 * @citelens-id: CL-LNS-HOK-001
 * @citelens-feature: lens
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 저자 관점 5축 조회·분석 실행 상태 관리 React 훅
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-HOK-001.md
 * @citelens-depends-on: CL-LNS-API-001, CL-LNS-MDL-001
 */
import { useCallback, useEffect, useState } from 'react';
import { fetchPaperLens, triggerAbstractLens } from '@/features/lens/api/lensApi';
import type { PaperLensResponse } from '@/features/lens/model/lensTypes';

export interface PaperLensState {
  readonly lens: PaperLensResponse | null;
  readonly loading: boolean;
  readonly analyzing: boolean;
  readonly errorMessage: string | null;
  readonly runAnalysis: () => Promise<void>;
}

export function usePaperLens(paperId: number | null): PaperLensState {
  const [lens, setLens] = useState<PaperLensResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [analyzing, setAnalyzing] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (paperId === null) {
      setLens(null);
      setErrorMessage(null);
      return;
    }
    const controller = new AbortController();
    setLoading(true);
    setErrorMessage(null);
    fetchPaperLens(paperId, controller.signal)
      .then((data) => {
        setLens(data);
        setLoading(false);
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setLens(null);
        setLoading(false);
        setErrorMessage(err instanceof Error ? err.message : '관점 결과를 불러오지 못했습니다.');
      });
    return () => controller.abort();
  }, [paperId]);

  const runAnalysis = useCallback(async () => {
    if (paperId === null) {
      return;
    }
    setAnalyzing(true);
    setErrorMessage(null);
    try {
      await triggerAbstractLens(paperId);
      const updated = await fetchPaperLens(paperId);
      setLens(updated);
    } catch (err: unknown) {
      setErrorMessage(err instanceof Error ? err.message : '관점 분석 실행에 실패했습니다.');
    } finally {
      setAnalyzing(false);
    }
  }, [paperId]);

  return { lens, loading, analyzing, errorMessage, runAnalysis };
}
