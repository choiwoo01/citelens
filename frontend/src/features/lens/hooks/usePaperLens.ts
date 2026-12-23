/**
 * @citelens-id: CL-LNS-HOK-001
 * @citelens-feature: lens
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 저자 관점 5축 조회(204 무소음)·선택형 자동 초록 분석·본문 비동기 폴링 훅
 * @citelens-reqs: FR-401, FR-402, FR-502
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-HOK-001.md
 * @citelens-depends-on: CL-LNS-API-001, CL-LNS-MDL-001, CL-SHR-API-001
 */
import { useCallback, useEffect, useRef, useState } from 'react';
import {
  fetchAnalysisJobStatus,
  fetchPaperLens,
  fetchPaperLensOptional,
  triggerAbstractLens,
  triggerFullTextLens,
} from '@/features/lens/api/lensApi';
import type { AnalysisJobResponse, PaperLensResponse } from '@/features/lens/model/lensTypes';
import { ApiError } from '@/shared/api/httpClient';

const POLL_INTERVAL_MS = 1_000;
const MAX_POLL_ATTEMPTS = 30;

function isTerminal(status: AnalysisJobResponse['status']): boolean {
  return status === 'DONE' || status === 'PARTIAL' || status === 'FAILED' || status === 'DLQ';
}

export function usePaperLens(paperId: number | null, autoAnalyze = false) {
  const [lens, setLens] = useState<PaperLensResponse | null>(null);
  const [job, setJob] = useState<AnalysisJobResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [analyzing, setAnalyzing] = useState(false);
  const [notYetAnalyzed, setNotYetAnalyzed] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const pollTimerRef = useRef<number | null>(null);
  const autoTriggeredRef = useRef<number | null>(null);
  const autoAnalyzeRef = useRef(autoAnalyze);
  autoAnalyzeRef.current = autoAnalyze;

  const clearPoll = useCallback(() => {
    if (pollTimerRef.current !== null) {
      window.clearTimeout(pollTimerRef.current);
      pollTimerRef.current = null;
    }
  }, []);

  const runAbstractAnalysis = useCallback(async () => {
    if (paperId === null) {
      return;
    }
    clearPoll();
    setAnalyzing(true);
    setNotYetAnalyzed(false);
    setErrorMessage(null);
    try {
      const receipt = await triggerAbstractLens(paperId);
      setJob(receipt);
      const updated = await fetchPaperLens(paperId);
      setLens(updated);
      setNotYetAnalyzed(false);
    } catch (err: unknown) {
      setErrorMessage(err instanceof Error ? err.message : '초록 관점 분석 실행에 실패했습니다.');
    } finally {
      setAnalyzing(false);
    }
  }, [paperId, clearPoll]);

  useEffect(() => {
    clearPoll();
    if (paperId === null) {
      autoTriggeredRef.current = null;
      setLens(null);
      setJob(null);
      setNotYetAnalyzed(false);
      setErrorMessage(null);
      return;
    }
    const controller = new AbortController();
    setLoading(true);
    setJob(null);
    setNotYetAnalyzed(false);
    setErrorMessage(null);
    fetchPaperLensOptional(paperId, controller.signal)
      .then((data) => {
        if (controller.signal.aborted) {
          return;
        }
        setLoading(false);
        if (data !== null) {
          setLens(data);
          setNotYetAnalyzed(false);
          return;
        }
        setLens(null);
        setNotYetAnalyzed(true);
        if (autoAnalyzeRef.current && autoTriggeredRef.current !== paperId) {
          autoTriggeredRef.current = paperId;
          void runAbstractAnalysis();
        }
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setLens(null);
        setLoading(false);
        if (err instanceof ApiError && err.problem.status === 404) {
          setNotYetAnalyzed(true);
          setErrorMessage(null);
          return;
        }
        setErrorMessage(err instanceof Error ? err.message : '관점 결과를 불러오지 못했습니다.');
      });
    return () => {
      clearPoll();
      controller.abort();
    };
  }, [paperId, clearPoll, runAbstractAnalysis]);

  const pollJob = useCallback(async (jobId: string, targetPaperId: number, attempt: number) => {
    try {
      const current = await fetchAnalysisJobStatus(jobId);
      setJob(current);
      if (current.status === 'DONE' || current.status === 'PARTIAL') {
        const updated = await fetchPaperLens(targetPaperId);
        setLens(updated);
        setAnalyzing(false);
        return;
      }
      if (isTerminal(current.status)) {
        setAnalyzing(false);
        const detail = current.lastErrorDetail ? ` — ${current.lastErrorDetail}` : '';
        setErrorMessage(`분석 작업이 ${current.status} 상태로 종료되었습니다 (${current.lastErrorCode ?? 'UNKNOWN'})${detail}`);
        return;
      }
      if (attempt >= MAX_POLL_ATTEMPTS) {
        setAnalyzing(false);
        return;
      }
      pollTimerRef.current = window.setTimeout(() => {
        void pollJob(jobId, targetPaperId, attempt + 1);
      }, POLL_INTERVAL_MS);
    } catch (err: unknown) {
      setAnalyzing(false);
      setErrorMessage(err instanceof Error ? err.message : '작업 상태 조회에 실패했습니다.');
    }
  }, []);

  const runFullTextAnalysis = useCallback(async () => {
    if (paperId === null) {
      return;
    }
    clearPoll();
    setAnalyzing(true);
    setNotYetAnalyzed(false);
    setErrorMessage(null);
    try {
      const receipt = await triggerFullTextLens(paperId);
      setJob(receipt);
      if (receipt.status === 'DONE' || receipt.status === 'PARTIAL') {
        const updated = await fetchPaperLens(paperId);
        setLens(updated);
        setNotYetAnalyzed(false);
        setAnalyzing(false);
        return;
      }
      await pollJob(receipt.jobId, paperId, 1);
    } catch (err: unknown) {
      setAnalyzing(false);
      setErrorMessage(err instanceof Error ? err.message : '본문 검증 분석 요청에 실패했습니다.');
    }
  }, [paperId, clearPoll, pollJob]);

  return { lens, job, loading, analyzing, notYetAnalyzed, errorMessage, runAbstractAnalysis, runFullTextAnalysis };
}
