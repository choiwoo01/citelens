/**
 * @citelens-id: CL-TRE-CMP-003
 * @citelens-feature: dependencytree
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 선택 노드 상세 인스펙터(메타·선행/후속 연결 목록·중심 탐색·관점/스크랩 액션)
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CMP-003.md
 * @citelens-depends-on: CL-PPR-MDL-001, CL-TRE-MDL-001
 */
import type { TreeEdge, TreeNode } from '@/features/dependencytree/model/treeTypes';
import type { ReviewStatus } from '@/features/paper/model/paperTypes';

export interface TreeNodeInspectorProps {
  readonly node: TreeNode | null;
  readonly seedPaperId: number;
  readonly nodes: readonly TreeNode[];
  readonly edges: readonly TreeEdge[];
  readonly isBookmarked: boolean;
  readonly onFocusNode: (paperId: number) => void;
  readonly onPivotRoot: (node: TreeNode) => void;
  readonly onInspectLens?: (node: TreeNode) => void;
  readonly onToggleBookmark?: (node: TreeNode) => void;
}

const REVIEW_LABEL: Readonly<Record<ReviewStatus, string>> = {
  VERIFIED_HIGH: '최상위 검증',
  PEER_REVIEWED: '동료심사',
  CONCERN_FLAGGED: '우려 표명',
  PREPRINT: '프리프린트',
  RETRACTED: '철회됨',
  EXCLUDED_NOISE: '제외',
};

export function TreeNodeInspector({
  node,
  seedPaperId,
  nodes,
  edges,
  isBookmarked,
  onFocusNode,
  onPivotRoot,
  onInspectLens,
  onToggleBookmark,
}: TreeNodeInspectorProps) {
  if (!node) {
    return (
      <div style={{ border: '1px solid #d8dee4', borderRadius: 6, padding: 10, fontSize: 12, color: '#57606a' }}>
        그래프의 노드나 읽기 순서 항목을 클릭하면 상세 정보와 연결된 선행·후속 논문이 여기에 표시됩니다.
      </div>
    );
  }

  const byId = new Map(nodes.map((n) => [n.paperId, n]));
  const prerequisites = edges
    .filter((e) => e.citingPaperId === node.paperId)
    .map((e) => ({ edge: e, target: byId.get(e.citedPaperId) }))
    .filter((x): x is { edge: TreeEdge; target: TreeNode } => Boolean(x.target));
  const followUps = edges
    .filter((e) => e.citedPaperId === node.paperId)
    .map((e) => ({ edge: e, target: byId.get(e.citingPaperId) }))
    .filter((x): x is { edge: TreeEdge; target: TreeNode } => Boolean(x.target));

  return (
    <aside aria-label="선택 노드 상세 인스펙터" style={{ border: '1px solid #d8dee4', borderRadius: 6, padding: 10, display: 'grid', gap: 8, fontSize: 12 }}>
      <div>
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center', marginBottom: 4 }}>
          <span style={{ padding: '1px 6px', borderRadius: 10, background: '#eaeef2', fontSize: 11 }}>
            {node.paperId === seedPaperId ? '기준 논문' : `${node.depth}홉`}
          </span>
          <span style={{ padding: '1px 6px', borderRadius: 10, background: '#ddf4ff', fontSize: 11 }}>
            {REVIEW_LABEL[node.reviewStatus]}
          </span>
          <span style={{ color: '#57606a', fontSize: 11 }}>읽기 #{node.readingOrderRank}</span>
        </div>
        <strong style={{ fontSize: 13 }}>{node.title}</strong>
        <div style={{ color: '#57606a', marginTop: 2 }}>
          {node.publishedYear} · {node.venueTier} · {node.documentType}
          {node.fwci !== null ? ` · FWCI ${node.fwci.toFixed(2)}` : ''}
          {` · 영향력 인용 ${node.influentialCitations}`}
          {node.hasCode ? ' · 코드 공개' : ''}
        </div>
      </div>

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {node.paperId !== seedPaperId && (
          <button type="button" onClick={() => onPivotRoot(node)} style={{ background: '#0969da', color: '#fff', border: 'none', borderRadius: 4, padding: '4px 8px', cursor: 'pointer' }}>
            이 논문 중심으로 트리 탐색
          </button>
        )}
        {onInspectLens && (
          <button type="button" onClick={() => onInspectLens(node)}>
            5축 저자 관점 보기
          </button>
        )}
        {onToggleBookmark && (
          <button type="button" onClick={() => onToggleBookmark(node)}>
            {isBookmarked ? '★ 스크랩 해제' : '☆ 노트에 스크랩'}
          </button>
        )}
      </div>

      <div>
        <div style={{ fontWeight: 600, marginBottom: 4 }}>선행 근거 ({prerequisites.length}편 — 이 논문이 인용)</div>
        {prerequisites.length === 0 ? (
          <span style={{ color: '#6e7781' }}>현재 트리 내 연결된 선행 논문이 없습니다.</span>
        ) : (
          <ul style={{ margin: 0, paddingLeft: 16, display: 'grid', gap: 3 }}>
            {prerequisites.map(({ edge, target }) => (
              <li key={`${edge.citingPaperId}-${edge.citedPaperId}`}>
                <button type="button" onClick={() => onFocusNode(target.paperId)} style={{ background: 'none', border: 'none', padding: 0, color: '#0969da', cursor: 'pointer', textAlign: 'left', fontSize: 12 }}>
                  {target.title} ({target.publishedYear})
                </button>{' '}
                <span style={{ color: '#57606a' }}>[{edge.dependencyReason}, 가중치 {edge.weight.toFixed(2)}]</span>
              </li>
            ))}
          </ul>
        )}
      </div>

      <div>
        <div style={{ fontWeight: 600, marginBottom: 4 }}>후속 인용 ({followUps.length}편 — 이 논문을 인용)</div>
        {followUps.length === 0 ? (
          <span style={{ color: '#6e7781' }}>현재 트리 내 연결된 후속 논문이 없습니다.</span>
        ) : (
          <ul style={{ margin: 0, paddingLeft: 16, display: 'grid', gap: 3 }}>
            {followUps.map(({ edge, target }) => (
              <li key={`${edge.citingPaperId}-${edge.citedPaperId}`}>
                <button type="button" onClick={() => onFocusNode(target.paperId)} style={{ background: 'none', border: 'none', padding: 0, color: '#0969da', cursor: 'pointer', textAlign: 'left', fontSize: 12 }}>
                  {target.title} ({target.publishedYear})
                </button>{' '}
                <span style={{ color: '#57606a' }}>[{edge.dependencyReason}, 가중치 {edge.weight.toFixed(2)}]</span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </aside>
  );
}
