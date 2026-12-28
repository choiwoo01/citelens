/**
 * @citelens-id: CL-TRE-CMP-001
 * @citelens-feature: dependencytree
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널
 * @citelens-reqs: FR-301, FR-302, FR-303
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CMP-001.md
 * @citelens-depends-on: CL-PPR-MDL-001, CL-TRE-CMP-002, CL-TRE-CMP-003, CL-TRE-CMP-004, CL-TRE-HOK-001, CL-TRE-HOK-002, CL-TRE-MDL-001
 */
import { Background, Controls, ReactFlow } from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import { useEffect, useState } from 'react';
import { DependencyTreeGuide } from '@/features/dependencytree/components/DependencyTreeGuide';
import { TreeEdgeContextCard } from '@/features/dependencytree/components/TreeEdgeContextCard';
import { TreeNodeInspector } from '@/features/dependencytree/components/TreeNodeInspector';
import { useDependencyTree } from '@/features/dependencytree/hooks/useDependencyTree';
import { useTreeNavigationHistory } from '@/features/dependencytree/hooks/useTreeNavigationHistory';
import type { DependencyTreeResponse, TreeDirection, TreeNode } from '@/features/dependencytree/model/treeTypes';
import type { ReviewStatus } from '@/features/paper/model/paperTypes';

export interface DependencyTreePanelProps {
  readonly paperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
  readonly onTreeLoaded?: (tree: DependencyTreeResponse) => void;
  readonly isBookmarked?: (paperId: number) => boolean;
  readonly onToggleBookmarkNode?: (node: TreeNode) => void;
  readonly onInspectLens?: (node: TreeNode) => void;
}

const REVIEW_LABEL: Readonly<Record<ReviewStatus, string>> = {
  VERIFIED_HIGH: '최상위 검증',
  PEER_REVIEWED: '동료심사',
  CONCERN_FLAGGED: '우려 표명',
  PREPRINT: '프리프린트',
  RETRACTED: '철회됨',
  EXCLUDED_NOISE: '제외',
};

export function DependencyTreePanel({
  paperId, onSelectPaper, onTreeLoaded, isBookmarked, onToggleBookmarkNode, onInspectLens,
}: DependencyTreePanelProps) {
  const [hops, setHops] = useState(3);
  const [direction, setDirection] = useState<TreeDirection>('BACKWARD');
  const [focusedPaperId, setFocusedPaperId] = useState<number | null>(null);
  const [selectedEdgeId, setSelectedEdgeId] = useState<string | null>(null);
  const history = useTreeNavigationHistory();
  const { data, loading, errorMessage, flowNodes, flowEdges, readingOrder } = useDependencyTree(
    paperId, hops, direction, focusedPaperId, selectedEdgeId
  );

  useEffect(() => {
    if (paperId !== null) {
      history.visit(paperId);
      setFocusedPaperId(paperId);
      setSelectedEdgeId(null);
    } else {
      setFocusedPaperId(null);
      setSelectedEdgeId(null);
    }
  }, [paperId]);

  useEffect(() => { setSelectedEdgeId(null); }, [direction, hops]);

  useEffect(() => {
    if (!data) return;
    const seedNode = data.nodes.find((n) => n.paperId === data.seedPaperId);
    if (seedNode) history.updateTitle(seedNode.paperId, seedNode.title);
    onTreeLoaded?.(data);
  }, [data]);

  const focusedNode = data?.nodes.find((n) => n.paperId === focusedPaperId) ?? null;
  const selectedEdge = data?.edges.find((e) => `${e.citingPaperId}-${e.citedPaperId}` === selectedEdgeId) ?? null;
  const readingIdx = readingOrder.findIndex((n) => n.paperId === focusedPaperId);
  const navigateTo = (id: number | null) => { if (id !== null) onSelectPaper(id); };
  const handlePivot = (node: TreeNode) => { history.visit(node.paperId, node.title); onSelectPaper(node.paperId); };
  const stepReadingOrder = (delta: number) => {
    if (readingOrder.length === 0) return;
    const nextNode = readingOrder[Math.max(0, Math.min(readingOrder.length - 1, (readingIdx >= 0 ? readingIdx : 0) + delta))];
    if (nextNode) setFocusedPaperId(nextNode.paperId);
  };

  return (
    <section className="cl-card">
      <div className="cl-card-header">
        <h2>선행 인용 의존성 트리 &amp; 신뢰성 전파 (`FR-301` · `FR-302` · `FR-303`)</h2>
        <div className="cl-filter-row">
          <button type="button" className="cl-btn cl-btn-sm cl-btn-tab" aria-pressed={direction === 'BACKWARD'} onClick={() => setDirection('BACKWARD')}>◀ 선행 근거 (이전 연구)</button>
          <button type="button" className="cl-btn cl-btn-sm cl-btn-tab" aria-pressed={direction === 'FORWARD'} onClick={() => setDirection('FORWARD')}>▶ 후속 인용 (이후 연구)</button>
          <label className="cl-check cl-meta">
            탐색 깊이
            <select className="cl-select" aria-label="탐색 깊이" value={hops} onChange={(e) => setHops(Number(e.target.value))}>
              <option value={1}>1홉</option><option value={2}>2홉</option><option value={3}>3홉</option>
            </select>
          </label>
        </div>
      </div>

      {history.entries.length > 0 && (
        <div className="cl-breadcrumb-bar" style={{ marginBottom: 10 }}>
          <button type="button" className="cl-btn cl-btn-sm" disabled={!history.canGoBack} onClick={() => { const t = history.entries[history.currentIndex - 1]?.paperId ?? null; history.goBack(); navigateTo(t); }}>◀ 이전</button>
          <button type="button" className="cl-btn cl-btn-sm" disabled={!history.canGoForward} onClick={() => { const t = history.entries[history.currentIndex + 1]?.paperId ?? null; history.goForward(); navigateTo(t); }}>▶ 다음</button>
          <button type="button" className="cl-btn cl-btn-sm" disabled={history.currentIndex <= 0} onClick={() => { const t = history.entries[0]?.paperId ?? null; history.resetToRoot(); navigateTo(t); }}>처음으로</button>
          <span className="cl-meta">경로:</span>
          {history.entries.map((entry, idx) => (
            <span key={`${entry.paperId}-${idx}`} style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
              {idx > 0 && <span>→</span>}
              <button type="button" className="cl-link-btn" style={{ fontSize: 12, fontWeight: idx === history.currentIndex ? 700 : 400, color: idx === history.currentIndex ? '#1f2328' : '#0969da' }} onClick={() => { history.goTo(idx); navigateTo(entry.paperId); }}>
                {entry.title.length > 26 ? `${entry.title.slice(0, 26)}…` : entry.title}
              </button>
            </span>
          ))}
        </div>
      )}

      {paperId === null && <p className="cl-empty">검색 또는 프리셋 결과에서 논문을 선택하면 선행 의존성 트리를 탐색합니다.</p>}
      {paperId !== null && loading && <><div className="cl-loading-bar" aria-hidden="true" /><p className="cl-empty">의존성 트리를 계산 중입니다...</p></>}
      {errorMessage && <p role="alert" className="cl-alert cl-alert-danger">{errorMessage}</p>}

      {data && !loading && (
        <div style={{ display: 'grid', gap: 10 }}>
          <DependencyTreeGuide direction={direction} />
          <div className="cl-filter-row">
            <span className="cl-badge cl-badge-neutral">노드 {data.meta.totalNodes}편</span>
            <span className="cl-badge cl-badge-neutral">사이클 제거 {data.meta.cycleRemovedCount}건</span>
            <span className={`cl-badge ${data.meta.cacheHit ? 'cl-badge-hit' : 'cl-badge-info'}`}>{data.meta.cacheHit ? 'Redis 캐시 HIT' : 'DB CTE 조회'}</span>
            {data.meta.partialGraph && <span className="cl-badge cl-badge-warn">허브 절삭 적용</span>}
            {(data.meta.mainPathPaperIds?.length ?? 0) > 0 && (
              <span className="cl-badge cl-badge-mainpath">★ 주경로(SPC) {data.meta.mainPathPaperIds?.length}편</span>
            )}
            {data.meta.truncationReasons?.map((reason) => (
              <span key={reason} className="cl-badge cl-badge-neutral">{reason}</span>
            ))}
          </div>

          {data.meta.retractedAncestorCount > 0 && (
            <div role="alert" className="cl-alert cl-alert-danger">근거 논문 중 철회된 논문 {data.meta.retractedAncestorCount}편 감지 — 결론 인용 전 원문 검증이 필요합니다.</div>
          )}
          {data.meta.concernAncestorCount > 0 && (
            <div role="status" className="cl-alert cl-alert-warn">근거 논문 중 우려 표명(EoC) 논문 {data.meta.concernAncestorCount}편 감지</div>
          )}
          {data.meta.preprintAncestorCount > 0 && (
            <div role="status" className="cl-alert cl-alert-info">근거 경로에 미심사 프리프린트 {data.meta.preprintAncestorCount}편 포함</div>
          )}

          <div className="cl-tree-grid">
            <div className="cl-tree-canvas">
              {flowNodes.length > 0 ? (
                <ReactFlow
                  nodes={flowNodes}
                  edges={flowEdges}
                  fitView
                  onNodeClick={(_e, node) => { const id = Number(node.id); if (Number.isFinite(id) && id > 0) setFocusedPaperId(id); }}
                  onNodeDoubleClick={(_e, node) => { const target = data.nodes.find((n) => String(n.paperId) === node.id); if (target) handlePivot(target); }}
                  onEdgeClick={(_e, edge) => setSelectedEdgeId(edge.id)}
                >
                  <Background />
                  <Controls />
                </ReactFlow>
              ) : (
                <p className="cl-empty" style={{ padding: 16 }}>
                  {direction === 'FORWARD' ? '로컬 DB에 적재된 후속 인용 논문이 아직 없습니다.' : '선행 인용 간선이 아직 적재되지 않은 논문입니다.'}
                </p>
              )}
            </div>
            <div style={{ display: 'grid', gap: 10, alignContent: 'start' }}>
              <TreeEdgeContextCard edge={selectedEdge} nodes={data.nodes} onClose={() => setSelectedEdgeId(null)} />
              <TreeNodeInspector
                node={focusedNode} seedPaperId={data.seedPaperId} nodes={data.nodes} edges={data.edges}
                isBookmarked={focusedNode && isBookmarked ? isBookmarked(focusedNode.paperId) : false}
                onFocusNode={setFocusedPaperId} onPivotRoot={handlePivot}
                onInspectLens={onInspectLens} onToggleBookmark={onToggleBookmarkNode}
              />
              <div className="cl-subcard" style={{ maxHeight: 220, overflowY: 'auto' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                  <h3 style={{ margin: 0, fontSize: 13 }}>추천 읽기 순서 (DAG)</h3>
                  <div style={{ display: 'flex', gap: 4 }}>
                    <button type="button" className="cl-btn cl-btn-sm" disabled={readingIdx <= 0} onClick={() => stepReadingOrder(-1)}>◀ 이전 단계</button>
                    <button type="button" className="cl-btn cl-btn-sm" disabled={readingOrder.length === 0 || readingIdx >= readingOrder.length - 1} onClick={() => stepReadingOrder(1)}>▶ 다음 단계</button>
                  </div>
                </div>
                <ol style={{ margin: 0, paddingLeft: 18, display: 'grid', gap: 4, fontSize: 12 }}>
                  {readingOrder.map((node) => (
                    <li key={node.paperId}>
                      <button type="button" className="cl-link-btn" style={{ fontSize: 12, fontWeight: focusedPaperId === node.paperId ? 700 : 400 }} onClick={() => setFocusedPaperId(node.paperId)}>{node.title}</button>{' '}
                      <span className="cl-meta">({node.publishedYear} · {REVIEW_LABEL[node.reviewStatus]})</span>
                    </li>
                  ))}
                </ol>
              </div>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
