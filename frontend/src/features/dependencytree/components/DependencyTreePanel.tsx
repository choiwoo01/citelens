/**
 * @citelens-id: CL-TRE-CMP-001
 * @citelens-feature: dependencytree
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: React Flow DAG·철회/우려 전파 경고 배너·추천 읽기 순서 패널
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CMP-001.md
 * @citelens-depends-on: CL-TRE-HOK-001, CL-PPR-MDL-001
 */
import { Background, Controls, ReactFlow } from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import { useState } from 'react';
import { useDependencyTree } from '@/features/dependencytree/hooks/useDependencyTree';
import type { ReviewStatus } from '@/features/paper/model/paperTypes';

export interface DependencyTreePanelProps {
  readonly paperId: number | null;
  readonly onSelectPaper: (paperId: number) => void;
}

const REVIEW_LABEL: Readonly<Record<ReviewStatus, string>> = {
  VERIFIED_HIGH: '최상위 검증',
  PEER_REVIEWED: '동료심사',
  CONCERN_FLAGGED: '우려 표명',
  PREPRINT: '프리프린트',
  RETRACTED: '철회됨',
  EXCLUDED_NOISE: '제외',
};

export function DependencyTreePanel({ paperId, onSelectPaper }: DependencyTreePanelProps) {
  const [hops, setHops] = useState(3);
  const { data, loading, errorMessage, flowNodes, flowEdges, readingOrder } = useDependencyTree(paperId, hops);

  return (
    <section style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem', marginTop: 16 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
        <h2 style={{ margin: 0 }}>선행 인용 의존성 트리 & 신뢰성 전파 (`FR-301` · `FR-302`)</h2>
        <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
          탐색 깊이
          <select aria-label="탐색 깊이" value={hops} onChange={(e) => setHops(Number(e.target.value))}>
            <option value={1}>1홉</option>
            <option value={2}>2홉</option>
            <option value={3}>3홉</option>
          </select>
        </label>
      </div>

      {paperId === null && <p style={{ color: '#57606a' }}>검색 또는 프리셋 결과에서 논문을 선택하면 선행 의존성 트리를 탐색합니다.</p>}
      {paperId !== null && loading && <p>의존성 트리를 계산 중입니다...</p>}
      {errorMessage && <p role="alert">{errorMessage}</p>}

      {data && !loading && (
        <div style={{ marginTop: 12, display: 'grid', gap: 12 }}>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', fontSize: 12 }}>
            <span style={{ padding: '2px 8px', borderRadius: 10, background: '#eaeef2' }}>노드 {data.meta.totalNodes}편</span>
            <span style={{ padding: '2px 8px', borderRadius: 10, background: '#eaeef2' }}>사이클 제거 {data.meta.cycleRemovedCount}건</span>
            <span style={{ padding: '2px 8px', borderRadius: 10, background: data.meta.cacheHit ? '#dafbe1' : '#ddf4ff' }}>
              {data.meta.cacheHit ? 'Redis 캐시 HIT' : 'DB CTE 조회'}
            </span>
            {data.meta.partialGraph && (
              <span style={{ padding: '2px 8px', borderRadius: 10, background: '#fff8c5' }}>허브 절삭 적용</span>
            )}
          </div>

          {data.meta.retractedAncestorCount > 0 && (
            <div role="alert" style={{ padding: '8px 12px', borderRadius: 6, background: '#ffebe9', border: '1px solid #cf222e', color: '#82071e', fontSize: 13 }}>
              근거 논문 중 철회된 논문 {data.meta.retractedAncestorCount}편 감지 — 결론 인용 전 원문 검증이 필요합니다.
            </div>
          )}
          {data.meta.concernAncestorCount > 0 && (
            <div role="status" style={{ padding: '8px 12px', borderRadius: 6, background: '#fff8c5', border: '1px solid #9a6700', color: '#633c01', fontSize: 13 }}>
              근거 논문 중 우려 표명(EoC) 논문 {data.meta.concernAncestorCount}편 감지
            </div>
          )}
          {data.meta.preprintAncestorCount > 0 && (
            <div role="status" style={{ padding: '8px 12px', borderRadius: 6, background: '#f6f8fa', border: '1px solid #8c959f', color: '#24292f', fontSize: 13 }}>
              근거 경로에 미심사 프리프린트 {data.meta.preprintAncestorCount}편 포함
            </div>
          )}

          <div style={{ display: 'grid', gridTemplateColumns: 'minmax(0, 2fr) minmax(0, 1fr)', gap: 12 }}>
            <div style={{ width: '100%', height: 360, minWidth: 0, position: 'relative', border: '1px solid #d8dee4', borderRadius: 6 }}>
              {flowNodes.length > 0 ? (
                <ReactFlow
                  nodes={flowNodes}
                  edges={flowEdges}
                  fitView
                  onNodeClick={(_event, node) => {
                    const id = Number(node.id);
                    if (Number.isFinite(id) && id > 0) {
                      onSelectPaper(id);
                    }
                  }}
                >
                  <Background />
                  <Controls />
                </ReactFlow>
              ) : (
                <p style={{ padding: 16, margin: 0, color: '#57606a', fontSize: 13 }}>
                  선행 인용 간선이 아직 적재되지 않은 논문입니다.
                </p>
              )}
            </div>
            <div style={{ border: '1px solid #d8dee4', borderRadius: 6, padding: 10, maxHeight: 360, overflowY: 'auto' }}>
              <h3 style={{ margin: '0 0 8px 0', fontSize: 14 }}>추천 읽기 순서 (DAG 위상 정렬)</h3>
              <ol style={{ margin: 0, paddingLeft: 18, display: 'grid', gap: 6, fontSize: 12 }}>
                {readingOrder.map((node) => (
                  <li key={node.paperId}>
                    <button
                      type="button"
                      onClick={() => onSelectPaper(node.paperId)}
                      style={{ background: 'none', border: 'none', padding: 0, textAlign: 'left', cursor: 'pointer', color: '#0969da' }}
                    >
                      {node.title}
                    </button>{' '}
                    <span style={{ color: '#57606a' }}>
                      ({node.publishedYear} · {REVIEW_LABEL[node.reviewStatus]})
                    </span>
                  </li>
                ))}
              </ol>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
