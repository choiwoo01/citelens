import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { DependencyTreePanel } from '@/features/dependencytree/components/DependencyTreePanel';

vi.mock('@xyflow/react', () => ({
  MarkerType: { ArrowClosed: 'arrowclosed' },
  ReactFlow: ({
    nodes,
    edges,
    onNodeClick,
    onEdgeClick,
  }: {
    nodes: Array<{ id: string; data: { label: string } }>;
    edges?: Array<{ id: string; label?: string }>;
    onNodeClick?: (_e: unknown, node: { id: string }) => void;
    onEdgeClick?: (_e: unknown, edge: { id: string }) => void;
  }) => (
    <div data-testid="mock-react-flow">
      {nodes.map((n) => (
        <button key={n.id} type="button" onClick={() => onNodeClick?.({}, { id: n.id })}>
          {n.data.label}
        </button>
      ))}
      {edges?.map((e) => (
        <button key={e.id} type="button" data-testid={`edge-${e.id}`} onClick={() => onEdgeClick?.({}, { id: e.id })}>
          {e.label ?? e.id}
        </button>
      ))}
    </div>
  ),
  Background: () => null,
  Controls: () => null,
}));

function buildTreeResponse(seedPaperId: number, direction: 'BACKWARD' | 'FORWARD' = 'BACKWARD') {
  return new Response(
    JSON.stringify({
      seedPaperId,
      meta: {
        requestedHops: 3,
        maxNodes: 30,
        totalNodes: 2,
        cycleRemovedCount: 1,
        retractedAncestorCount: 1,
        concernAncestorCount: 1,
        preprintAncestorCount: 1,
        partialGraph: false,
        cacheHit: true,
        direction,
        truncationReasons: ['CYCLE_REMOVED'],
        mainPathPaperIds: [2, 1],
      },
      nodes: [
        {
          paperId: 1,
          title: 'Seed Paper',
          publishedYear: 2025,
          venueTier: 'TOP_CONF',
          reviewStatus: 'VERIFIED_HIGH',
          documentType: 'CONFERENCE_MAIN',
          fwci: 4.5,
          depth: seedPaperId === 1 ? 0 : 1,
          readingOrderRank: 2,
          hasCode: true,
          influentialCitations: 50,
        },
        {
          paperId: 2,
          title: 'Retracted Foundation',
          publishedYear: 2020,
          venueTier: 'TOP_JOURNAL',
          reviewStatus: 'RETRACTED',
          documentType: 'RESEARCH_ARTICLE',
          fwci: 1.2,
          depth: seedPaperId === 2 ? 0 : 1,
          readingOrderRank: 1,
          hasCode: false,
          influentialCitations: 20,
        },
      ],
      edges: [
        {
          citingPaperId: 1,
          citedPaperId: 2,
          edgeRole: 'PRIMARY',
          weight: 0.9,
          dependencyReason: 'METHODOLOGY',
          isInfluential: true,
          citationStance: 'CONTRASTING',
          citationContexts: ['Unlike the prior method, this reduces latency.'],
        },
      ],
    }),
    { status: 200, headers: { 'Content-Type': 'application/json' } }
  );
}

describe('DependencyTreePanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('does not fetch when paperId is null', () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch');
    render(<DependencyTreePanel paperId={null} onSelectPaper={vi.fn()} />);
    expect(fetchSpy).toHaveBeenCalledTimes(0);
    expect(screen.getByText(/논문을 선택하면 선행 의존성 트리를 탐색합니다/)).toBeTruthy();
  });

  it('renders guide, inspector on focus, pivot history, reading steps, and FORWARD toggle', async () => {
    const onSelect = vi.fn();
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(buildTreeResponse(1, 'BACKWARD'))
      .mockResolvedValueOnce(buildTreeResponse(1, 'FORWARD'))
      .mockResolvedValueOnce(buildTreeResponse(2, 'FORWARD'));

    const { rerender } = render(<DependencyTreePanel paperId={1} onSelectPaper={onSelect} />);

    await waitFor(() => {
      expect(screen.getByText(/선행 근거 모드:/)).toBeTruthy();
      expect(screen.getByText(/근거 논문 중 철회된 논문 1편 감지/)).toBeTruthy();
      expect(screen.getByText(/근거 논문 중 우려 표명\(EoC\) 논문 1편 감지/)).toBeTruthy();
      expect(screen.getByText(/근거 경로에 미심사 프리프린트 1편 포함/)).toBeTruthy();
      expect(screen.getByText('Redis 캐시 HIT')).toBeTruthy();
      expect(screen.getByText(/주경로\(SPC\) 2편/)).toBeTruthy();
      expect(screen.getByText('CYCLE_REMOVED')).toBeTruthy();
    });

    // Edge click opens TreeEdgeContextCard with stance and context snippet, closes cleanly, and re-opens
    fireEvent.click(screen.getByTestId('edge-1-2'));
    expect(screen.getByLabelText('선택 인용 간선 문맥').textContent).toContain('Unlike the prior method, this reduces latency.');
    fireEvent.click(screen.getByRole('button', { name: '닫기' }));
    expect(screen.queryByLabelText('선택 인용 간선 문맥')).toBeNull();
    fireEvent.click(screen.getByTestId('edge-1-2'));
    expect(screen.getByLabelText('선택 인용 간선 문맥')).toBeTruthy();

    // Click reading order item -> focuses inspector WITHOUT calling onSelectPaper yet
    fireEvent.click(screen.getByRole('button', { name: 'Retracted Foundation' }));
    expect(onSelect).not.toHaveBeenCalled();
    expect(screen.getByLabelText('선택 노드 상세 인스펙터').textContent).toContain('Retracted Foundation');

    // Reading order next step moves focus back to Seed Paper
    fireEvent.click(screen.getByRole('button', { name: '▶ 다음 단계' }));
    expect(screen.getByLabelText('선택 노드 상세 인스펙터').textContent).toContain('Seed Paper');

    // Toggle FORWARD mode sends direction=FORWARD and clears selected edge
    fireEvent.click(screen.getByRole('button', { name: '▶ 후속 인용 (이후 연구)' }));
    await waitFor(() => {
      expect(screen.getByText(/후속 인용 모드:/)).toBeTruthy();
    });
    expect(screen.queryByLabelText('선택 인용 간선 문맥')).toBeNull();
    expect(String(fetchSpy.mock.calls[1]?.[0] ?? '')).toContain('direction=FORWARD');

    // Focus Retracted Foundation and click Pivot -> updates parent & history
    fireEvent.click(screen.getByRole('button', { name: 'Retracted Foundation' }));
    fireEvent.click(screen.getByRole('button', { name: '이 논문 중심으로 트리 탐색' }));
    expect(onSelect).toHaveBeenCalledWith(2);

    rerender(<DependencyTreePanel paperId={2} onSelectPaper={onSelect} />);
    await waitFor(() => {
      const backBtn = screen.getByRole('button', { name: '◀ 이전' }) as HTMLButtonElement;
      expect(backBtn.disabled).toBe(false);
    });
    fireEvent.click(screen.getByRole('button', { name: '◀ 이전' }));
    expect(onSelect).toHaveBeenLastCalledWith(1);
  });

  it('hides stale tree and renders error alert when subsequent fetch fails', async () => {
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(buildTreeResponse(1, 'BACKWARD'))
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            type: 'https://citelens.dev/errors/internal_error',
            title: 'Internal server error',
            status: 500,
            detail: 'Tree unavailable',
            errorCode: 'INTERNAL_ERROR',
            traceId: 't-tree',
          }),
          { status: 500, headers: { 'Content-Type': 'application/problem+json' } }
        )
      );

    const { rerender } = render(<DependencyTreePanel paperId={1} onSelectPaper={vi.fn()} />);
    await waitFor(() => expect(screen.getByText('Redis 캐시 HIT')).toBeTruthy());

    rerender(<DependencyTreePanel paperId={99} onSelectPaper={vi.fn()} />);
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Tree unavailable');
      expect(screen.queryByText('Redis 캐시 HIT')).toBeNull();
    });
  });
});
