/**
 * @citelens-id: CL-TRE-HOK-001
 * @citelens-feature: dependencytree
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 의존성 트리 조회 및 Dagre 좌→우 레이아웃·React Flow 노드/간선 변환 훅
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-HOK-001.md
 * @citelens-depends-on: CL-TRE-API-001, CL-TRE-MDL-001, CL-PPR-MDL-001
 */
import dagre from '@dagrejs/dagre';
import type { Edge, Node } from '@xyflow/react';
import { useEffect, useMemo, useState } from 'react';
import { fetchDependencyTree } from '@/features/dependencytree/api/treeApi';
import type { DependencyTreeResponse, TreeNode } from '@/features/dependencytree/model/treeTypes';
import type { ReviewStatus } from '@/features/paper/model/paperTypes';

const NODE_WIDTH = 220;
const NODE_HEIGHT = 64;

const STATUS_STYLE: Readonly<Record<ReviewStatus, { readonly bg: string; readonly border: string }>> = {
  VERIFIED_HIGH: { bg: '#dafbe1', border: '#1a7f37' },
  PEER_REVIEWED: { bg: '#ddf4ff', border: '#0969da' },
  CONCERN_FLAGGED: { bg: '#fff8c5', border: '#9a6700' },
  PREPRINT: { bg: '#eaeef2', border: '#6e7781' },
  RETRACTED: { bg: '#ffebe9', border: '#cf222e' },
  EXCLUDED_NOISE: { bg: '#eaeef2', border: '#8c959f' },
};

function buildFlowElements(response: DependencyTreeResponse): {
  readonly flowNodes: Node[];
  readonly flowEdges: Edge[];
} {
  const graph = new dagre.graphlib.Graph();
  graph.setDefaultEdgeLabel(() => ({}));
  graph.setGraph({ rankdir: 'LR', nodesep: 28, ranksep: 64 });

  for (const node of response.nodes) {
    graph.setNode(String(node.paperId), { width: NODE_WIDTH, height: NODE_HEIGHT });
  }
  for (const edge of response.edges) {
    graph.setEdge(String(edge.citingPaperId), String(edge.citedPaperId));
  }
  dagre.layout(graph);

  const flowNodes: Node[] = response.nodes.map((node) => {
    const pos = graph.node(String(node.paperId)) as { x: number; y: number } | undefined;
    const style = STATUS_STYLE[node.reviewStatus];
    const shortTitle = node.title.length > 34 ? `${node.title.slice(0, 34)}…` : node.title;
    return {
      id: String(node.paperId),
      position: {
        x: (pos?.x ?? 0) - NODE_WIDTH / 2,
        y: (pos?.y ?? 0) - NODE_HEIGHT / 2,
      },
      data: {
        label: `#${node.readingOrderRank} ${shortTitle} (${node.publishedYear})`,
        paperId: node.paperId,
      },
      style: {
        width: NODE_WIDTH,
        minHeight: NODE_HEIGHT,
        background: style.bg,
        border: `${node.depth === 0 ? 3 : 1.5}px solid ${style.border}`,
        borderRadius: 8,
        fontSize: 12,
        padding: 6,
      },
    };
  });

  const flowEdges: Edge[] = response.edges.map((edge) => ({
    id: `${edge.citingPaperId}-${edge.citedPaperId}`,
    source: String(edge.citingPaperId),
    target: String(edge.citedPaperId),
    animated: edge.edgeRole === 'PRIMARY' && edge.isInfluential,
    style: {
      stroke: edge.edgeRole === 'PRIMARY' ? '#0969da' : '#8c959f',
      strokeWidth: edge.edgeRole === 'PRIMARY' ? 2 : 1.2,
      strokeDasharray: edge.edgeRole === 'CROSS_LINK' ? '4 4' : undefined,
    },
    label: edge.dependencyReason,
    labelStyle: { fontSize: 10, fill: '#57606a' },
  }));

  return { flowNodes, flowEdges };
}

export function useDependencyTree(paperId: number | null, hops: number) {
  const [data, setData] = useState<DependencyTreeResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (paperId === null) {
      setData(null);
      setLoading(false);
      setErrorMessage(null);
      return;
    }

    const controller = new AbortController();
    setLoading(true);
    setErrorMessage(null);

    fetchDependencyTree(paperId, hops, 30, controller.signal)
      .then((res) => {
        setData(res);
        setLoading(false);
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setErrorMessage(err instanceof Error ? err.message : '의존성 트리를 불러오지 못했습니다.');
        setLoading(false);
      });

    return () => controller.abort();
  }, [paperId, hops]);

  const { flowNodes, flowEdges } = useMemo(
    () => (data ? buildFlowElements(data) : { flowNodes: [] as Node[], flowEdges: [] as Edge[] }),
    [data]
  );

  const readingOrder: readonly TreeNode[] = useMemo(
    () => (data ? [...data.nodes].sort((a, b) => a.readingOrderRank - b.readingOrderRank) : []),
    [data]
  );

  return { data, loading, errorMessage, flowNodes, flowEdges, readingOrder };
}
