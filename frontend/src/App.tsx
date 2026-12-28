/**
 * @citelens-id: CL-SHR-CMP-001
 * @citelens-feature: shared
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터)
 * @citelens-reqs: NFR-06, FR-101, FR-103, FR-201, FR-301, FR-303, FR-304, FR-401, FR-403, FR-404
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CMP-001.md
 * @citelens-depends-on: CL-FLT-CMP-001, CL-ING-CMP-001, CL-LNS-CMP-001, CL-LNS-CMP-003, CL-LNS-CMP-004, CL-PPR-CMP-001, CL-PPR-MDL-001, CL-SHR-CMP-002, CL-SHR-CMP-003, CL-SHR-CMP-004, CL-SHR-HOK-001, CL-SHR-HOK-002, CL-SHR-HOK-003, CL-SHR-MDL-003, CL-TRE-CMP-001, CL-TRE-CMP-005, CL-TRE-CMP-006, CL-TRE-MDL-001
 */
import { useCallback, useMemo, useState } from 'react';
import { DependencyTreePanel } from '@/features/dependencytree/components/DependencyTreePanel';
import { RelatedWorksPanel } from '@/features/dependencytree/components/RelatedWorksPanel';
import { RetractionImpactPanel } from '@/features/dependencytree/components/RetractionImpactPanel';
import type { TreeNode } from '@/features/dependencytree/model/treeTypes';
import { FilterAssistPanel } from '@/features/filterassist/components/FilterAssistPanel';
import { PaperImportBar } from '@/features/ingestion/components/PaperImportBar';
import { AuthorTrajectoryPanel } from '@/features/lens/components/AuthorTrajectoryPanel';
import { DiffLensPanel } from '@/features/lens/components/DiffLensPanel';
import { PaperLensPanel } from '@/features/lens/components/PaperLensPanel';
import { PaperSearchPanel } from '@/features/paper/components/PaperSearchPanel';
import type {
  ActivePaperFilterSnapshot,
  AppliedFilterPreset,
  PaperSummary,
} from '@/features/paper/model/paperTypes';
import { AppFooter } from '@/shared/components/AppFooter';
import { AppHeader } from '@/shared/components/AppHeader';
import { ResearchNotebookPanel } from '@/shared/components/ResearchNotebookPanel';
import { useResearchNotebook } from '@/shared/hooks/useResearchNotebook';
import { useSystemMeta } from '@/shared/hooks/useSystemMeta';
import { useUrlDeepLink } from '@/shared/hooks/useUrlDeepLink';
import { formatSingleNoteAsMarkdown } from '@/shared/model/researchNotebookExport';

interface ComparePaperRef {
  readonly paperId: number;
  readonly title: string;
}

export function App() {
  const { data, loading, errorMessage } = useSystemMeta();
  const { selectedPaperId, setSelectedPaperId } = useUrlDeepLink();
  const [appliedPreset, setAppliedPreset] = useState<AppliedFilterPreset | null>(null);
  const [compareItems, setCompareItems] = useState<readonly ComparePaperRef[]>([]);
  const {
    notes,
    bookmarkedCount,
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
  } = useResearchNotebook();

  const comparePaperIds = useMemo(() => compareItems.map((i) => i.paperId), [compareItems]);

  const handleToggleComparePaper = useCallback((paper: PaperSummary) => {
    setCompareItems((prev) => {
      if (prev.some((i) => i.paperId === paper.paperId)) {
        return prev.filter((i) => i.paperId !== paper.paperId);
      }
      if (prev.length >= 5) return prev;
      return [...prev, { paperId: paper.paperId, title: paper.title }];
    });
  }, []);

  const handleAddCurrentToCompare = useCallback(() => {
    if (selectedPaperId === null) return;
    const matched = notes.find((n) => n.paperId === selectedPaperId);
    const title = matched?.title ?? `Paper #${selectedPaperId}`;
    setCompareItems((prev) => {
      if (prev.some((i) => i.paperId === selectedPaperId) || prev.length >= 5) return prev;
      return [...prev, { paperId: selectedPaperId, title }];
    });
  }, [selectedPaperId, notes]);

  const handleRemoveComparePaper = useCallback((paperId: number) => {
    setCompareItems((prev) => prev.filter((i) => i.paperId !== paperId));
  }, []);

  const handleClearCompare = useCallback(() => setCompareItems([]), []);

  const handleResolveCompareTitles = useCallback(
    (papers: readonly ComparePaperRef[]) => {
      setCompareItems((prev) => {
        let changed = false;
        const next = prev.map((item) => {
          const found = papers.find((p) => p.paperId === item.paperId);
          if (found && item.title.startsWith('Paper #') && found.title !== item.title) {
            changed = true;
            return { ...item, title: found.title };
          }
          return item;
        });
        return changed ? next : prev;
      });
    },
    []
  );

  const handleApplyPreset = useCallback((preset: AppliedFilterPreset) => {
    setAppliedPreset(preset);
    const el = document.getElementById('paper-search-panel');
    if (el && typeof el.scrollIntoView === 'function') {
      el.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }, []);

  const handlePresetSampleClick = useCallback(
    (paper: PaperSummary, presetLabel: string) => {
      recordPaperView(paper, { source: 'PRESET', label: presetLabel, summary: '샘플 논문 클릭' });
    },
    [recordPaperView]
  );

  const handleSearchPaperSelect = useCallback(
    (paper: PaperSummary, ctx: ActivePaperFilterSnapshot) => {
      recordPaperView(paper, ctx);
    },
    [recordPaperView]
  );

  const handleInspectLensFromTree = useCallback(
    (node: TreeNode) => {
      recordTreeNodeView(node, '의존성 트리 인스펙터');
      setSelectedPaperId(node.paperId);
    },
    [recordTreeNodeView, setSelectedPaperId]
  );

  const handleCopyCurrentLensMarkdown = useCallback(() => {
    const note = notes.find((n) => n.paperId === selectedPaperId);
    if (note && navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
      void navigator.clipboard.writeText(formatSingleNoteAsMarkdown(note));
    }
  }, [notes, selectedPaperId]);

  const handleToggleBookmarkNode = useCallback(
    (node: TreeNode) => toggleBookmarkNode(node, '의존성 트리'),
    [toggleBookmarkNode]
  );

  const handleToggleCurrentBookmark = useCallback(() => {
    if (selectedPaperId !== null) toggleBookmark(selectedPaperId);
  }, [selectedPaperId, toggleBookmark]);

  return (
    <main className="cl-shell">
      <AppHeader data={data} loading={loading} errorMessage={errorMessage} />
      <PaperImportBar onSelectPaper={setSelectedPaperId} />
      <FilterAssistPanel
        onSelectPaper={setSelectedPaperId}
        onApplyPreset={handleApplyPreset}
        onSelectPaperSummary={handlePresetSampleClick}
      />

      <div className="cl-main-grid">
        <PaperSearchPanel
          selectedPaperId={selectedPaperId}
          onSelectPaper={setSelectedPaperId}
          appliedPreset={appliedPreset}
          onSelectPaperSummary={handleSearchPaperSelect}
          isBookmarked={isBookmarked}
          onToggleBookmark={toggleBookmarkPaper}
          comparePaperIds={comparePaperIds}
          onToggleComparePaper={handleToggleComparePaper}
        />
        <PaperLensPanel
          paperId={selectedPaperId}
          onLensLoaded={attachLens}
          isBookmarked={selectedPaperId !== null ? isBookmarked(selectedPaperId) : false}
          onToggleBookmark={selectedPaperId !== null ? handleToggleCurrentBookmark : undefined}
          onCopyMarkdown={handleCopyCurrentLensMarkdown}
        />
      </div>

      <DiffLensPanel
        compareItems={compareItems}
        selectedPaperId={selectedPaperId}
        onAddCurrentPaper={handleAddCurrentToCompare}
        onRemovePaper={handleRemoveComparePaper}
        onClear={handleClearCompare}
        onSelectPaper={setSelectedPaperId}
        onResolveTitles={handleResolveCompareTitles}
      />
      <AuthorTrajectoryPanel paperId={selectedPaperId} onSelectPaper={setSelectedPaperId} />

      <DependencyTreePanel
        paperId={selectedPaperId}
        onSelectPaper={setSelectedPaperId}
        onTreeLoaded={attachTree}
        isBookmarked={isBookmarked}
        onToggleBookmarkNode={handleToggleBookmarkNode}
        onInspectLens={handleInspectLensFromTree}
      />
      <RelatedWorksPanel paperId={selectedPaperId} onSelectPaper={setSelectedPaperId} />
      <RetractionImpactPanel paperId={selectedPaperId} onSelectPaper={setSelectedPaperId} />

      <ResearchNotebookPanel
        notes={notes}
        bookmarkedCount={bookmarkedCount}
        onSelectPaper={setSelectedPaperId}
        onToggleBookmark={toggleBookmark}
        onUpdateMemo={updateMemo}
        onRemoveNote={removeNote}
        onClearUnbookmarked={clearUnbookmarked}
        onClearAll={clearAll}
      />
      <AppFooter />
    </main>
  );
}
