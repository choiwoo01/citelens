/**
 * @citelens-id: CL-TRE-HOK-002
 * @citelens-feature: dependencytree
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 의존성 트리 브라우저형 이전/다음 탐색 스택 및 경로 브레드크럼 훅
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-HOK-002.md
 * @citelens-depends-on: CL-TRE-MDL-001
 */
import { useCallback, useState } from 'react';
import type { TreeHistoryEntry } from '@/features/dependencytree/model/treeTypes';

interface HistoryState {
  readonly entries: readonly TreeHistoryEntry[];
  readonly index: number;
}

const EMPTY_HISTORY: HistoryState = { entries: [], index: -1 };

export function useTreeNavigationHistory() {
  const [state, setState] = useState<HistoryState>(EMPTY_HISTORY);

  const visit = useCallback((paperId: number, title?: string) => {
    setState((prev) => {
      const current = prev.index >= 0 ? prev.entries[prev.index] : undefined;
      if (current && current.paperId === paperId) {
        if (title && current.title !== title) {
          const updated = prev.entries.map((entry, idx) =>
            idx === prev.index ? { ...entry, title } : entry
          );
          return { ...prev, entries: updated };
        }
        return prev;
      }
      const nextEntries = [
        ...prev.entries.slice(0, prev.index + 1),
        { paperId, title: title ?? `논문 #${paperId}` },
      ];
      return { entries: nextEntries, index: nextEntries.length - 1 };
    });
  }, []);

  const updateTitle = useCallback((paperId: number, title: string) => {
    setState((prev) => {
      const needsUpdate = prev.entries.some((e) => e.paperId === paperId && e.title !== title);
      if (!needsUpdate) {
        return prev;
      }
      return {
        ...prev,
        entries: prev.entries.map((e) => (e.paperId === paperId ? { ...e, title } : e)),
      };
    });
  }, []);

  const goBack = useCallback((): number | null => {
    let target: number | null = null;
    setState((prev) => {
      if (prev.index <= 0) {
        return prev;
      }
      const nextIndex = prev.index - 1;
      target = prev.entries[nextIndex]?.paperId ?? null;
      return { ...prev, index: nextIndex };
    });
    return target;
  }, []);

  const goForward = useCallback((): number | null => {
    let target: number | null = null;
    setState((prev) => {
      if (prev.index >= prev.entries.length - 1) {
        return prev;
      }
      const nextIndex = prev.index + 1;
      target = prev.entries[nextIndex]?.paperId ?? null;
      return { ...prev, index: nextIndex };
    });
    return target;
  }, []);

  const goTo = useCallback((targetIndex: number): number | null => {
    let target: number | null = null;
    setState((prev) => {
      if (targetIndex < 0 || targetIndex >= prev.entries.length) {
        return prev;
      }
      target = prev.entries[targetIndex]?.paperId ?? null;
      return { ...prev, index: targetIndex };
    });
    return target;
  }, []);

  const resetToRoot = useCallback((): number | null => goTo(0), [goTo]);

  return {
    entries: state.entries,
    currentIndex: state.index,
    canGoBack: state.index > 0,
    canGoForward: state.index >= 0 && state.index < state.entries.length - 1,
    visit,
    updateTitle,
    goBack,
    goForward,
    goTo,
    resetToRoot,
  };
}
