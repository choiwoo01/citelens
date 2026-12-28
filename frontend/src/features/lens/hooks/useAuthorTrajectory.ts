/**
 * @citelens-id: CL-LNS-HOK-003
 * @citelens-feature: lens
 * @citelens-layer: hooks
 * @citelens-pattern: CustomHook
 * @citelens-role: 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회(204 무소음)·생성 훅
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-HOK-003.md
 * @citelens-depends-on: CL-LNS-API-002, CL-LNS-MDL-002, CL-SHR-API-001
 */
import { useCallback, useEffect, useRef, useState } from 'react';
import {
  fetchAuthorTrajectoryOptional,
  fetchPaperAuthors,
  generateAuthorTrajectory,
} from '@/features/lens/api/diffTrajectoryApi';
import type {
  AuthorTrajectoryResponse,
  PaperAuthorItem,
} from '@/features/lens/model/diffAndTrajectoryTypes';
import { ApiError } from '@/shared/api/httpClient';

export function useAuthorTrajectory(paperId: number | null) {
  const [authors, setAuthors] = useState<readonly PaperAuthorItem[]>([]);
  const [selectedAuthorId, setSelectedAuthorId] = useState<string | null>(null);
  const [selectNonce, setSelectNonce] = useState(0);
  const [trajectory, setTrajectory] = useState<AuthorTrajectoryResponse | null>(null);
  const [loadingAuthors, setLoadingAuthors] = useState(false);
  const [loadingTrajectory, setLoadingTrajectory] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [notYetGenerated, setNotYetGenerated] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const authorsAbortRef = useRef<AbortController | null>(null);
  const trajAbortRef = useRef<AbortController | null>(null);

  useEffect(() => {
    authorsAbortRef.current?.abort();
    trajAbortRef.current?.abort();
    setAuthors([]);
    setSelectedAuthorId(null);
    setTrajectory(null);
    setNotYetGenerated(false);
    setErrorMessage(null);
    setLoadingAuthors(false);
    setLoadingTrajectory(false);
    setGenerating(false);
    if (paperId === null) return;

    const controller = new AbortController();
    authorsAbortRef.current = controller;
    setLoadingAuthors(true);
    fetchPaperAuthors(paperId, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return;
        setAuthors(res.authors);
        if (res.authors.length > 0) {
          setSelectedAuthorId(res.authors[0]!.openAlexAuthorId);
        }
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return;
        setErrorMessage(
          err instanceof ApiError
            ? err.problem.detail || err.problem.title
            : err instanceof Error
              ? err.message
              : '저자 목록 조회에 실패했습니다.'
        );
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoadingAuthors(false);
      });
    return () => controller.abort();
  }, [paperId]);

  const loadTrajectory = useCallback((authorId: string) => {
    const trimmed = authorId.trim();
    if (!trimmed) return;
    trajAbortRef.current?.abort();
    const controller = new AbortController();
    trajAbortRef.current = controller;
    setGenerating(false);
    setTrajectory(null);
    setNotYetGenerated(false);
    setErrorMessage(null);
    setLoadingTrajectory(true);

    fetchAuthorTrajectoryOptional(trimmed, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return;
        if (res === null) {
          setNotYetGenerated(true);
        } else {
          setTrajectory(res);
        }
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return;
        setErrorMessage(
          err instanceof ApiError
            ? err.problem.detail || err.problem.title
            : err instanceof Error
              ? err.message
              : '저자 궤적 조회에 실패했습니다.'
        );
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoadingTrajectory(false);
      });
  }, []);

  useEffect(() => {
    if (selectedAuthorId) {
      loadTrajectory(selectedAuthorId);
    }
    return () => trajAbortRef.current?.abort();
  }, [selectedAuthorId, selectNonce, loadTrajectory]);

  const selectAuthor = useCallback((authorId: string) => {
    const trimmed = authorId.trim();
    if (!trimmed) return;
    setSelectedAuthorId(trimmed);
    setSelectNonce((n) => n + 1);
  }, []);

  const runGenerate = useCallback(
    async (forceRefresh = false) => {
      if (!selectedAuthorId) return;
      trajAbortRef.current?.abort();
      const controller = new AbortController();
      trajAbortRef.current = controller;
      setLoadingTrajectory(false);
      setGenerating(true);
      setErrorMessage(null);

      try {
        const res = await generateAuthorTrajectory(selectedAuthorId, forceRefresh, controller.signal);
        if (!controller.signal.aborted) {
          setTrajectory(res);
          setNotYetGenerated(false);
        }
      } catch (err: unknown) {
        if (controller.signal.aborted) return;
        setErrorMessage(
          err instanceof ApiError
            ? err.problem.detail || err.problem.title
            : err instanceof Error
              ? err.message
              : '저자 관점 진화 궤적 생성에 실패했습니다.'
        );
      } finally {
        if (!controller.signal.aborted) setGenerating(false);
      }
    },
    [selectedAuthorId]
  );

  return {
    authors,
    selectedAuthorId,
    trajectory,
    loadingAuthors,
    loadingTrajectory,
    generating,
    notYetGenerated,
    errorMessage,
    selectAuthor,
    runGenerate,
  };
}
