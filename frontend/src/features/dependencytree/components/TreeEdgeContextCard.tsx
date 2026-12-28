/**
 * @citelens-id: CL-TRE-CMP-004
 * @citelens-feature: dependencytree
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 선택 간선의 지지·반박·언급 입장 및 Semantic Scholar 인용 문맥 카드
 * @citelens-reqs: FR-303
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CMP-004.md
 * @citelens-depends-on: CL-TRE-MDL-001
 */
import type { CitationStance, TreeEdge, TreeNode } from '@/features/dependencytree/model/treeTypes';

export interface TreeEdgeContextCardProps {
  readonly edge: TreeEdge | null;
  readonly nodes: readonly TreeNode[];
  readonly onClose: () => void;
}

const STANCE_META: Readonly<Record<CitationStance, { readonly label: string; readonly cls: string }>> = {
  SUPPORTING: { label: '지지 (SUPPORTING)', cls: 'cl-badge-verified' },
  CONTRASTING: { label: '반박/대조 (CONTRASTING)', cls: 'cl-badge-danger' },
  MENTIONING: { label: '단순 언급 (MENTIONING)', cls: 'cl-badge-info' },
  UNCLASSIFIED: { label: '미분류 (UNCLASSIFIED)', cls: 'cl-badge-neutral' },
};

export function TreeEdgeContextCard({ edge, nodes, onClose }: TreeEdgeContextCardProps) {
  if (!edge) {
    return null;
  }
  const byId = new Map(nodes.map((n) => [n.paperId, n.title]));
  const stance = edge.citationStance ?? 'UNCLASSIFIED';
  const badge = STANCE_META[stance];
  const snippets = edge.citationContexts ?? [];

  return (
    <aside aria-label="선택 인용 간선 문맥" className="cl-subcard cl-edge-card">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
        <div className="cl-filter-row">
          <span className={`cl-badge ${badge.cls}`}>{badge.label}</span>
          <span className="cl-badge cl-badge-neutral">{edge.dependencyReason}</span>
          <span className="cl-meta">가중치 {edge.weight.toFixed(2)}</span>
        </div>
        <button type="button" className="cl-btn cl-btn-sm" onClick={onClose}>
          닫기
        </button>
      </div>
      <div className="cl-meta">
        <strong>{byId.get(edge.citingPaperId) ?? `#${edge.citingPaperId}`}</strong> →{' '}
        <strong>{byId.get(edge.citedPaperId) ?? `#${edge.citedPaperId}`}</strong>
      </div>
      {snippets.length > 0 ? (
        <ul className="cl-quote-list">
          {snippets.map((snippet, idx) => (
            <li key={`${edge.citingPaperId}-${edge.citedPaperId}-${idx}`}>&ldquo;{snippet}&rdquo;</li>
          ))}
        </ul>
      ) : (
        <p className="cl-meta" style={{ margin: 0 }}>
          아직 수집된 인용 문맥 스니펫이 없습니다.
        </p>
      )}
    </aside>
  );
}
