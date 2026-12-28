/**
 * @citelens-id: CL-LNS-HOK-002
 * @citelens-feature: lens
 * @citelens-layer: hooks
 * @citelens-pattern: CustomHook
 * @citelens-role: Diff Lens 비교 바구니(2~5편)·0-LLM 매트릭스·종합·Outbox 일괄 큐잉 훅
 * @citelens-reqs: FR-403
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-HOK-002.md
 * @citelens-depends-on: CL-LNS-API-002, CL-LNS-MDL-002, CL-SHR-API-001
 */
import { useCallback, useEffect, useRef, useState } from 'react';
import { comparePaperLenses } from '@/features/lens/api/diffTrajectoryApi';
import type { DiffLensResponse } from '@/features/lens/model/diffAndTrajectoryTypes';
import { ApiError } from '@/shared/api/httpClient';

export const MAX_COMPARE_PAPERS = 5;

export function useDiffLens(
  paperIds: readonly number[],
  onBasketNotice?: (message: string) => void
) {
  const [data, setData] = useState<DiffLensResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const abortRef = useRef<AbortController | null>(null);
  const basketKey = paperIds.join(',');

  useEffect(() => {
    abortRef.current?.abort();
    setData(null);
    setErrorMessage(null);
    setLoading(false);
    return () => abortRef.current?.abort();
  }, [basketKey]);

  const executeCompare = useCallback(
    async (includeSynthesis: boolean, enqueueMissing: boolean) => {
      if (paperIds.length < 2) {
        onBasketNotice?.('비교할 논문을 2~5편 선택하세요.');
        setErrorMessage('Diff Lens 비교는 최소 2편의 논문이 필요합니다.');
        return;
      }
      abortRef.current?.abort();
      const controller = new AbortController();
      abortRef.current = controller;
      setLoading(true);
      setErrorMessage(null);

      try {
        const res = await comparePaperLenses(
          { paperIds, includeSynthesis, enqueueMissing },
          controller.signal
        );
        if (!controller.signal.aborted) {
          setData(res);
        }
      } catch (err: unknown) {
        if (controller.signal.aborted) return;
        setData(null);
        setErrorMessage(
          err instanceof ApiError
            ? err.problem.detail || err.problem.title
            : err instanceof Error
              ? err.message
              : 'Diff Lens 비교 요청에 실패했습니다.'
        );
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    },
    [paperIds, onBasketNotice]
  );

  const runMatrix = useCallback(() => executeCompare(false, false), [executeCompare]);
  const runSynthesis = useCallback(() => executeCompare(true, false), [executeCompare]);
  const enqueueMissing = useCallback(() => executeCompare(false, true), [executeCompare]);

  return { data, loading, errorMessage, runMatrix, runSynthesis, enqueueMissing };
}
