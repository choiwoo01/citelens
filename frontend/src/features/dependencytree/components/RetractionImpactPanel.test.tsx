import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { RetractionImpactPanel } from '@/features/dependencytree/components/RetractionImpactPanel';

describe('RetractionImpactPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('renders blast radius stats, truncation warning, and critical badges', async () => {
    const onSelect = vi.fn();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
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
            {
              paperId: 9,
              title: 'Downstream Method Paper',
              publishedYear: 2024,
              venueTier: 'TOP_CONF',
              reviewStatus: 'VERIFIED_HIGH',
              hop: 1,
              intentType: 'METHODOLOGY',
              citationStance: 'SUPPORTING',
              isInfluential: true,
              criticalDependency: true,
            },
          ],
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<RetractionImpactPanel paperId={5} onSelectPaper={onSelect} />);
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Data fabrication');
      expect(screen.getByRole('status').textContent).toContain('100편');
      expect(screen.getByText('핵심 의존')).toBeTruthy();
      expect(screen.getByText('1홉 30편')).toBeTruthy();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Downstream Method Paper' }));
    expect(onSelect).toHaveBeenCalledWith(9);
  });
});
