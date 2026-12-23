/**
 * @citelens-id: CL-SHR-CMP-001
 * @citelens-feature: shared
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: CiteLens v2.0 통합 워크벤치 셸(헤더 + 프리셋 + 검색/관점 + 트리 + 연구 노트)
 * @citelens-reqs: NFR-06, FR-101, FR-201, FR-301, FR-401
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CMP-001.md
 * @citelens-depends-on: CL-FLT-CMP-001, CL-LNS-CMP-001, CL-PPR-CMP-001, CL-PPR-MDL-001, CL-SHR-CMP-002, CL-SHR-HOK-001, CL-SHR-HOK-002, CL-SHR-MDL-003, CL-TRE-CMP-001, CL-TRE-MDL-001
 */
import { useCallback, useState } from 'react';
import { DependencyTreePanel } from '@/features/dependencytree/components/DependencyTreePanel';
import type { TreeNode } from '@/features/dependencytree/model/treeTypes';
import { FilterAssistPanel } from '@/features/filterassist/components/FilterAssistPanel';
import { PaperLensPanel } from '@/features/lens/components/PaperLensPanel';
import { PaperSearchPanel } from '@/features/paper/components/PaperSearchPanel';
import type {
  ActivePaperFilterSnapshot,
  AppliedFilterPreset,
  PaperSummary,
} from '@/features/paper/model/paperTypes';
import { ResearchNotebookPanel } from '@/shared/components/ResearchNotebookPanel';
import { useResearchNotebook } from '@/shared/hooks/useResearchNotebook';
import { useSystemMeta } from '@/shared/hooks/useSystemMeta';
import { formatSingleNoteAsMarkdown } from '@/shared/model/researchNotebookExport';

export function App() {
  const { data, loading, errorMessage } = useSystemMeta();
  const [selectedPaperId, setSelectedPaperId] = useState<number | null>(null);
  const [appliedPreset, setAppliedPreset] = useState<AppliedFilterPreset | null>(null);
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
    [recordTreeNodeView]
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
      <header className="cl-header">
        <div className="cl-brand">
          <h1>
            CiteLens <span className="cl-brand-pill">v2.0</span>
          </h1>
          <p>동료심사 검증 논문 의존성 트리 · 하이브리드 RRF 검색 · 5축 저자 관점 분석 워크벤치</p>
        </div>

        <section className="cl-status-card" aria-label="백엔드 연결 상태">
          <h2>백엔드 연결 상태</h2>
          {loading && <p style={{ margin: 0 }}>시스템 메타 정보를 조회 중입니다...</p>}
          {!loading && errorMessage && (
            <p role="alert" className="cl-alert cl-alert-danger" style={{ color: '#82071e' }}>
              연결 대기 중: {errorMessage}
            </p>
          )}
          {!loading && data && (
            <dl>
              <dt>서비스</dt>
              <dd>{data.service}</dd>
              <dt>LLM 모델</dt>
              <dd>
                {data.llmProvider} ({data.filterModel} / {data.lensModel})
              </dd>
              <dt>프롬프트</dt>
              <dd>
                {data.filterPromptVersion} / {data.lensPromptVersion} (v{data.lensSchemaVersion})
              </dd>
            </dl>
          )}
        </section>
      </header>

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
        />
        <PaperLensPanel
          paperId={selectedPaperId}
          onLensLoaded={attachLens}
          isBookmarked={selectedPaperId !== null ? isBookmarked(selectedPaperId) : false}
          onToggleBookmark={selectedPaperId !== null ? handleToggleCurrentBookmark : undefined}
          onCopyMarkdown={handleCopyCurrentLensMarkdown}
        />
      </div>

      <DependencyTreePanel
        paperId={selectedPaperId}
        onSelectPaper={setSelectedPaperId}
        onTreeLoaded={attachTree}
        isBookmarked={isBookmarked}
        onToggleBookmarkNode={handleToggleBookmarkNode}
        onInspectLens={handleInspectLensFromTree}
      />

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
    </main>
  );
}
