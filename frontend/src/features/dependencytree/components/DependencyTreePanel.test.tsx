import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { DependencyTreePanel } from '@/features/dependencytree/components/DependencyTreePanel';

vi.mock('@xyflow/react', () => ({
  ReactFlow: ({ nodes }: { nodes: Array<{ id: string; data: { label: string } }> }) => (
    <div data-testid="mock-react-flow">
      {nodes.map((n) => (
        <span key={n.id}>{n.data.label}</span>
      ))}
    </div>
  ),
  Background: () => null,
  Controls: () => null,
}));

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

  it('renders integrity warning banners, DAG nodes, and reading order selection', async () => {
    const onSelect = vi.fn();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          seedPaperId: 1,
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
              depth: 0,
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
              depth: 1,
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
            },
          ],
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<DependencyTreePanel paperId={1} onSelectPaper={onSelect} />);

    await waitFor(() => {
      expect(screen.getByText(/근거 논문 중 철회된 논문 1편 감지/)).toBeTruthy();
      expect(screen.getByText(/근거 논문 중 우려 표명\(EoC\) 논문 1편 감지/)).toBeTruthy();
      expect(screen.getByText(/근거 경로에 미심사 프리프린트 1편 포함/)).toBeTruthy();
      expect(screen.getByText('Redis 캐시 HIT')).toBeTruthy();
      expect(screen.getByTestId('mock-react-flow')).toBeTruthy();
    });

    fireEvent.click(screen.getByRole('button', { name: 'Retracted Foundation' }));
    expect(onSelect).toHaveBeenCalledWith(2);
  });
});
