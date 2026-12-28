import { renderHook, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { useDependencyTree } from '@/features/dependencytree/hooks/useDependencyTree';
import { useRelatedWorks } from '@/features/dependencytree/hooks/useRelatedWorks';
import { useRetractionImpact } from '@/features/dependencytree/hooks/useRetractionImpact';

function treeJson(seedPaperId: number, direction: 'BACKWARD' | 'FORWARD') {
  return new Response(
    JSON.stringify({
      seedPaperId,
      meta: {
        requestedHops: 3,
        maxNodes: 30,
        totalNodes: 2,
        cycleRemovedCount: 0,
        retractedAncestorCount: 0,
        concernAncestorCount: 0,
        preprintAncestorCount: 0,
        partialGraph: false,
        cacheHit: false,
        direction,
        truncationReasons: ['COMPLETE'],
        mainPathPaperIds: [1, 2],
      },
      nodes: [
        { paperId: 1, title: 'Old Core', publishedYear: 2018, venueTier: 'TOP_CONF', reviewStatus: 'VERIFIED_HIGH', documentType: 'CONFERENCE_MAIN', fwci: 4, depth: direction === 'FORWARD' ? 0 : 1, readingOrderRank: 1, hasCode: false, influentialCitations: 50 },
        { paperId: 2, title: 'New Seed', publishedYear: 2024, venueTier: 'TOP_CONF', reviewStatus: 'VERIFIED_HIGH', documentType: 'CONFERENCE_MAIN', fwci: 3, depth: direction === 'FORWARD' ? 1 : 0, readingOrderRank: 2, hasCode: true, influentialCitations: 20 },
      ],
      edges: [
        { citingPaperId: 2, citedPaperId: 1, edgeRole: 'PRIMARY', weight: 0.9, dependencyReason: 'METHOD_EXTENSION', isInfluential: true, citationStance: 'SUPPORTING', citationContexts: [] },
      ],
    }),
    { status: 200, headers: { 'Content-Type': 'application/json' } }
  );
}

describe('dependencytree data hooks', () => {
  afterEach(() => vi.restoreAllMocks());

  it('clears stale tree data on failure, highlights main path in both directions, and ignores aborted resolves', async () => {
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(treeJson(2, 'BACKWARD'))
      .mockResolvedValueOnce(treeJson(1, 'FORWARD'))
      .mockRejectedValueOnce(new Error('HTTP 500'));

    const { result, rerender } = renderHook(
      ({ id, dir }: { id: number | null; dir: 'BACKWARD' | 'FORWARD' }) => useDependencyTree(id, 3, dir),
      { initialProps: { id: 2 as number | null, dir: 'BACKWARD' as 'BACKWARD' | 'FORWARD' } }
    );

    await waitFor(() => expect(result.current.data?.seedPaperId).toBe(2));
    expect(result.current.flowEdges[0]?.style?.stroke).toBe('#d97706');

    rerender({ id: 1, dir: 'FORWARD' });
    await waitFor(() => expect(result.current.data?.seedPaperId).toBe(1));
    expect(result.current.flowEdges[0]?.style?.stroke).toBe('#d97706');

    rerender({ id: 99, dir: 'BACKWARD' });
    await waitFor(() => expect(result.current.errorMessage).toContain('HTTP 500'));
    expect(result.current.data).toBeNull();
    expect(fetchSpy).toHaveBeenCalledTimes(3);

    // Late resolve after abort must be ignored
    let resolveLate!: (r: Response) => void;
    fetchSpy.mockImplementationOnce(() => new Promise<Response>((res) => { resolveLate = res; }));
    rerender({ id: 77, dir: 'BACKWARD' });
    rerender({ id: null, dir: 'BACKWARD' });
    resolveLate(treeJson(77, 'BACKWARD'));
    await new Promise((r) => setTimeout(r, 0));
    expect(result.current.data).toBeNull();
  });

  it('ignores aborted resolves and reports errors in useRelatedWorks and useRetractionImpact', async () => {
    let resolveRel!: (r: Response) => void;
    let resolveImp!: (r: Response) => void;
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockImplementationOnce(() => new Promise<Response>((res) => { resolveRel = res; }))
      .mockRejectedValueOnce(new Error('Related boom'));

    const rel = renderHook(({ id }: { id: number | null }) => useRelatedWorks(id, 10), { initialProps: { id: 1 as number | null } });
    rel.rerender({ id: null });
    resolveRel(new Response(JSON.stringify({ seedPaperId: 1, cacheHit: false, timedOutFallback: false, priorWorks: [], derivativeWorks: [] }), { status: 200 }));
    await new Promise((r) => setTimeout(r, 0));
    expect(rel.result.current.data).toBeNull();

    rel.rerender({ id: 2 });
    await waitFor(() => expect(rel.result.current.errorMessage).toContain('Related boom'));

    fetchSpy
      .mockImplementationOnce(() => new Promise<Response>((res) => { resolveImp = res; }))
      .mockRejectedValueOnce(new Error('Impact boom'));
    const imp = renderHook(({ id }: { id: number | null }) => useRetractionImpact(id, 3), { initialProps: { id: 1 as number | null } });
    imp.rerender({ id: null });
    resolveImp(new Response(JSON.stringify({ seedPaperId: 1 }), { status: 200 }));
    await new Promise((r) => setTimeout(r, 0));
    expect(imp.result.current.data).toBeNull();

    imp.rerender({ id: 2 });
    await waitFor(() => expect(imp.result.current.errorMessage).toContain('Impact boom'));
  });
});
