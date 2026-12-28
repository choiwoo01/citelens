/**
 * @citelens-id: CL-TRE-HOK-001
 * @citelens-feature: dependencytree
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 의존성 트리 조회·Dagre 레이아웃·SPC 주경로 및 선택 간선 강조 훅
 * @citelens-reqs: FR-301, FR-302, FR-303, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-HOK-001.md
 * @citelens-depends-on: CL-TRE-API-001, CL-TRE-MDL-001, CL-PPR-MDL-001
 */
import dagre from '@dagrejs/dagre';
import { type Edge, MarkerType, type Node } from '@xyflow/react';
import { useEffect, useMemo, useState } from 'react';
import { fetchDependencyTree } from '@/features/dependencytree/api/treeApi';
import type {
  CitationStance,
  DependencyTreeResponse,
  TreeDirection,
  TreeNode,
} from '@/features/dependencytree/model/treeTypes';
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

const STANCE_TAG: Readonly<Record<CitationStance, string>> = {
  SUPPORTING: '지지',
  CONTRASTING: '반박',
  MENTIONING: '언급',
  UNCLASSIFIED: '',
};

function buildMainPathEdgeSet(ids: readonly number[] | undefined): Set<string> {
  const set = new Set<string>();
  if (!ids || ids.length < 2) {
    return set;
  }
  for (let i = 0; i + 1 < ids.length; i++) {
    set.add(`${ids[i + 1]}-${ids[i]}`); // citing-cited key
  }
  return set;
}

function buildFlowElements(
  response: DependencyTreeResponse,
  direction: TreeDirection,
  focusedPaperId: number | null,
  selectedEdgeId: string | null
): { readonly flowNodes: Node[]; readonly flowEdges: Edge[] } {
  const graph = new dagre.graphlib.Graph();
  graph.setDefaultEdgeLabel(() => ({}));
  graph.setGraph({ rankdir: 'LR', nodesep: 28, ranksep: 64 });

  for (const node of response.nodes) {
    graph.setNode(String(node.paperId), { width: NODE_WIDTH, height: NODE_HEIGHT });
  }
  for (const edge of response.edges) {
    const src = direction === 'FORWARD' ? edge.citedPaperId : edge.citingPaperId;
    const dst = direction === 'FORWARD' ? edge.citingPaperId : edge.citedPaperId;
    graph.setEdge(String(src), String(dst));
  }
  dagre.layout(graph);

  const mainPathNodeSet = new Set(response.meta.mainPathPaperIds ?? []);
  const mainPathEdgeSet = buildMainPathEdgeSet(response.meta.mainPathPaperIds);

  const flowNodes: Node[] = response.nodes.map((node) => {
    const pos = graph.node(String(node.paperId)) as { x: number; y: number } | undefined;
    const style = STATUS_STYLE[node.reviewStatus];
    const shortTitle = node.title.length > 34 ? `${node.title.slice(0, 34)}…` : node.title;
    const isFocused = focusedPaperId === node.paperId;
    const onMainPath = mainPathNodeSet.has(node.paperId);
    const borderColor = onMainPath ? '#b57b00' : style.border;
    return {
      id: String(node.paperId),
      position: {
        x: (pos?.x ?? 0) - NODE_WIDTH / 2,
        y: (pos?.y ?? 0) - NODE_HEIGHT / 2,
      },
      data: {
        label: `${onMainPath ? '★ ' : ''}#${node.readingOrderRank} ${shortTitle} (${node.publishedYear})`,
        paperId: node.paperId,
      },
      style: {
        width: NODE_WIDTH,
        minHeight: NODE_HEIGHT,
        background: onMainPath ? '#fffbeb' : style.bg,
        border: `${node.depth === 0 || onMainPath ? 2.5 : 1.5}px solid ${borderColor}`,
        boxShadow: isFocused ? '0 0 0 3px #0969da' : onMainPath ? '0 0 0 1.5px #f59e0b' : undefined,
        borderRadius: 8,
        fontSize: 12,
        padding: 6,
      },
    };
  });

  const flowEdges: Edge[] = response.edges.map((edge) => {
    const edgeId = `${edge.citingPaperId}-${edge.citedPaperId}`;
    const src = direction === 'FORWARD' ? edge.citedPaperId : edge.citingPaperId;
    const dst = direction === 'FORWARD' ? edge.citingPaperId : edge.citedPaperId;
    const touchesFocus =
      focusedPaperId === null ||
      edge.citingPaperId === focusedPaperId ||
      edge.citedPaperId === focusedPaperId;
    const onMainPath = mainPathEdgeSet.has(edgeId);
    const isSelected = selectedEdgeId === edgeId;
    const strokeColor = isSelected
      ? '#cf222e'
      : onMainPath
        ? '#d97706'
        : edge.citationStance === 'CONTRASTING'
          ? '#cf222e'
          : edge.edgeRole === 'PRIMARY'
            ? '#0969da'
            : '#8c959f';
    const stanceSuffix = edge.citationStance ? STANCE_TAG[edge.citationStance] : '';
    return {
      id: edgeId,
      source: String(src),
      target: String(dst),
      animated: onMainPath || (edge.edgeRole === 'PRIMARY' && edge.isInfluential),
      markerEnd: { type: MarkerType.ArrowClosed, color: strokeColor },
      style: {
        stroke: strokeColor,
        strokeWidth: isSelected ? 3.2 : onMainPath ? 2.8 : edge.edgeRole === 'PRIMARY' ? 2 : 1.2,
        strokeDasharray: !onMainPath && edge.edgeRole === 'CROSS_LINK' ? '4 4' : undefined,
        opacity: isSelected || onMainPath || touchesFocus ? 1 : 0.25,
      },
      label: stanceSuffix ? `${edge.dependencyReason} · ${stanceSuffix}` : edge.dependencyReason,
      labelStyle: { fontSize: 10, fill: onMainPath ? '#92400e' : '#57606a' },
    };
  });

  return { flowNodes, flowEdges };
}

export function useDependencyTree(
  paperId: number | null,
  hops: number,
  direction: TreeDirection = 'BACKWARD',
  focusedPaperId: number | null = null,
  selectedEdgeId: string | null = null
) {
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
    setData(null);
    setLoading(true);
    setErrorMessage(null);

    fetchDependencyTree(paperId, hops, 30, direction, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) {
          return;
        }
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
  }, [paperId, hops, direction]);

  const { flowNodes, flowEdges } = useMemo(
    () =>
      data
        ? buildFlowElements(data, direction, focusedPaperId, selectedEdgeId)
        : { flowNodes: [] as Node[], flowEdges: [] as Edge[] },
    [data, direction, focusedPaperId, selectedEdgeId]
  );

  const readingOrder: readonly TreeNode[] = useMemo(
    () => (data ? [...data.nodes].sort((a, b) => a.readingOrderRank - b.readingOrderRank) : []),
    [data]
  );

  return { data, loading, errorMessage, flowNodes, flowEdges, readingOrder };
}
