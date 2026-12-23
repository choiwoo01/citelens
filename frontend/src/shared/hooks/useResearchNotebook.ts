/**
 * @citelens-id: CL-SHR-HOK-002
 * @citelens-feature: shared
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: localStorage 기반 열람 기록·스크랩·메모·관점/트리 자동 병합 상태 관리 훅
 * @citelens-reqs: FR-101, FR-201, FR-301, FR-401
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-HOK-002.md
 * @citelens-depends-on: CL-LNS-MDL-001, CL-PPR-MDL-001, CL-SHR-MDL-002, CL-TRE-MDL-001
 */
import { useCallback, useEffect, useMemo, useState } from 'react';
import type { DependencyTreeResponse, TreeNode } from '@/features/dependencytree/model/treeTypes';
import type { PaperLensResponse } from '@/features/lens/model/lensTypes';
import type { ActivePaperFilterSnapshot, PaperSummary } from '@/features/paper/model/paperTypes';
import {
  attachLensToNotes,
  attachTreeToNotes,
  describeFilterSnapshot,
  type RecordedPaperNote,
  type ResearchFilterContext,
  upsertTreeNodeNote,
  upsertViewedPaper,
} from '@/shared/model/researchNotebook';

const STORAGE_KEY = 'citelens.researchNotebook.v1';

function loadNotes(): readonly RecordedPaperNote[] {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return [];
    }
    const parsed: unknown = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as RecordedPaperNote[]) : [];
  } catch {
    return [];
  }
}

export function useResearchNotebook() {
  const [notes, setNotes] = useState<readonly RecordedPaperNote[]>(() => loadNotes());

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(notes));
    } catch {
      // Quota or privacy-mode storage restriction: keep in-memory state working.
    }
  }, [notes]);

  const recordPaperView = useCallback(
    (paper: PaperSummary, ctx: ActivePaperFilterSnapshot | ResearchFilterContext) => {
      const normalized = 'domainProfile' in ctx ? describeFilterSnapshot(ctx) : ctx;
      setNotes((prev) => upsertViewedPaper(prev, paper, normalized, new Date().toISOString()));
    },
    []
  );

  const recordTreeNodeView = useCallback((node: TreeNode, label: string) => {
    const context: ResearchFilterContext = {
      source: 'TREE',
      label,
      summary: `depth ${node.depth} · ${node.reviewStatus}`,
    };
    setNotes((prev) => upsertTreeNodeNote(prev, node, context, new Date().toISOString()));
  }, []);

  const attachLens = useCallback((lens: PaperLensResponse) => {
    setNotes((prev) => attachLensToNotes(prev, lens));
  }, []);

  const attachTree = useCallback((tree: DependencyTreeResponse) => {
    setNotes((prev) => attachTreeToNotes(prev, tree));
  }, []);

  const toggleBookmark = useCallback((paperId: number) => {
    setNotes((prev) =>
      prev.map((n) => (n.paperId === paperId ? { ...n, bookmarked: !n.bookmarked } : n))
    );
  }, []);

  const toggleBookmarkPaper = useCallback(
    (paper: PaperSummary, ctx: ActivePaperFilterSnapshot | ResearchFilterContext) => {
      const normalized = 'domainProfile' in ctx ? describeFilterSnapshot(ctx) : ctx;
      setNotes((prev) => {
        const upserted = upsertViewedPaper(prev, paper, normalized, new Date().toISOString());
        return upserted.map((n) =>
          n.paperId === paper.paperId ? { ...n, bookmarked: !n.bookmarked } : n
        );
      });
    },
    []
  );

  const toggleBookmarkNode = useCallback((node: TreeNode, label: string) => {
    const context: ResearchFilterContext = {
      source: 'TREE',
      label,
      summary: `depth ${node.depth} · ${node.reviewStatus}`,
    };
    setNotes((prev) => {
      const upserted = upsertTreeNodeNote(prev, node, context, new Date().toISOString());
      return upserted.map((n) =>
        n.paperId === node.paperId ? { ...n, bookmarked: !n.bookmarked } : n
      );
    });
  }, []);

  const updateMemo = useCallback((paperId: number, memo: string) => {
    setNotes((prev) => prev.map((n) => (n.paperId === paperId ? { ...n, memo } : n)));
  }, []);

  const removeNote = useCallback((paperId: number) => {
    setNotes((prev) => prev.filter((n) => n.paperId !== paperId));
  }, []);

  const clearUnbookmarked = useCallback(() => {
    setNotes((prev) => prev.filter((n) => n.bookmarked));
  }, []);

  const clearAll = useCallback(() => {
    setNotes([]);
  }, []);

  const bookmarkedIds = useMemo(
    () => new Set(notes.filter((n) => n.bookmarked).map((n) => n.paperId)),
    [notes]
  );

  const isBookmarked = useCallback((paperId: number) => bookmarkedIds.has(paperId), [bookmarkedIds]);

  return {
    notes,
    bookmarkedCount: bookmarkedIds.size,
    isBookmarked,
    recordPaperView,
    recordTreeNodeView,
    attachLens,
    attachTree,
    toggleBookmark,
    toggleBookmarkPaper,
    toggleBookmarkNode,
    updateMemo,
    removeNote,
    clearUnbookmarked,
    clearAll,
  };
}
