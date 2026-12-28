import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { RetractionImpactPanel } from '@/features/dependencytree/components/RetractionImpactPanel';

describe('RetractionImpactPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('handles null paperId, renders stats/truncation/hop counts, and refetches on hop change', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch');
    const { rerender } = render(<RetractionImpactPanel paperId={null} onSelectPaper={vi.fn()} />);
    expect(fetchSpy).not.toHaveBeenCalled();

    const onSelect = vi.fn();
    fetchSpy
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            seedPaperId: 5,
            seedTitle: 'Retracted Seed',
            seedReviewStatus: 'RETRACTED',
            retractionReason: 'Data fabrication',
            retractionNoticeDoi: '10.1000/retract',
            maxHops: 3,
            totalImpactedPapers: 100,
            criticalMethodOrResultCount: 12,
            truncated: true,
            countsByHop: { '1': 30, '2': 70 },
            impactedPapers: [
              { paperId: 9, title: 'Downstream Method Paper', publishedYear: 2024, venueTier: 'TOP_CONF', reviewStatus: 'VERIFIED_HIGH', hop: 1, intentType: 'METHODOLOGY', citationStance: 'CONTRASTING', isInfluential: true, criticalDependency: false },
              { paperId: 10, title: 'Critical Result Paper', publishedYear: 2024, venueTier: 'TOP_CONF', reviewStatus: 'PEER_REVIEWED', hop: 2, intentType: 'RESULT', citationStance: 'SUPPORTING', isInfluential: true, criticalDependency: true },
            ],
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            seedPaperId: 5,
            seedTitle: 'Retracted Seed',
            seedReviewStatus: 'RETRACTED',
            retractionReason: null,
            retractionNoticeDoi: null,
            maxHops: 1,
            totalImpactedPapers: 0,
            criticalMethodOrResultCount: 0,
            truncated: true,
            countsByHop: {},
            impactedPapers: [],
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            type: 'https://citelens.dev/errors/internal_error',
            title: 'Internal server error',
            status: 500,
            detail: 'Impact failed',
            errorCode: 'INTERNAL_ERROR',
            traceId: 't-imp',
          }),
          { status: 500, headers: { 'Content-Type': 'application/problem+json' } }
        )
      );

    rerender(<RetractionImpactPanel paperId={5} onSelectPaper={onSelect} />);
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Data fabrication');
      expect(screen.getByRole('status').textContent).toContain('100편');
      expect(screen.getByText('1홉 30편')).toBeTruthy();
      expect(screen.getByText('2홉 70편')).toBeTruthy();
      expect(screen.getByText('CONTRASTING')).toBeTruthy();
      expect(screen.getByText('Critical Result Paper')).toBeTruthy();
      expect(screen.getAllByText('핵심 의존')).toHaveLength(1);
    });
    fireEvent.click(screen.getByRole('button', { name: 'Downstream Method Paper' }));
    expect(onSelect).toHaveBeenCalledWith(9);

    fireEvent.change(screen.getByLabelText('영향 반경 깊이'), { target: { value: '1' } });
    await waitFor(() => {
      expect(screen.getByText(/조회 상한\/타임아웃으로 인해 하위 논문을 불러오지 못했습니다/)).toBeTruthy();
      expect(screen.queryByText('감지된 하위 인용 논문이 없습니다.')).toBeNull();
    });
    expect(String(fetchSpy.mock.calls[1]?.[0] ?? '')).toContain('hops=1');

    rerender(<RetractionImpactPanel paperId={6} onSelectPaper={onSelect} />);
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Impact failed');
    });
  });
});
