import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { RelatedWorksPanel } from '@/features/dependencytree/components/RelatedWorksPanel';

describe('RelatedWorksPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('renders prior and derivative works with Redis hit badge and selects paper on click', async () => {
    const onSelect = vi.fn();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          seedPaperId: 10,
          cacheHit: true,
          timedOutFallback: false,
          priorWorks: [{ paperId: 1, title: 'Prior Classic', publishedYear: 2018, venueTier: 'TOP_CONF', reviewStatus: 'VERIFIED_HIGH', sharedCitationCount: 4, citationCount: 2000, fwci: 5.5 }],
          derivativeWorks: [{ paperId: 2, title: 'Derivative Study', publishedYear: 2025, venueTier: 'TOP_JOURNAL', reviewStatus: 'PEER_REVIEWED', sharedCitationCount: 3, citationCount: 40, fwci: 1.9 }],
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<RelatedWorksPanel paperId={10} onSelectPaper={onSelect} />);
    await waitFor(() => {
      expect(screen.getByText('Redis 캐시 HIT')).toBeTruthy();
      expect(screen.getByText('Prior Classic')).toBeTruthy();
      expect(screen.getByText('Derivative Study')).toBeTruthy();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Prior Classic' }));
    expect(onSelect).toHaveBeenCalledWith(1);
  });

  it('renders degraded fallback banner when timedOutFallback is true', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({ seedPaperId: 10, cacheHit: false, timedOutFallback: true, priorWorks: [], derivativeWorks: [] }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );
    render(<RelatedWorksPanel paperId={10} onSelectPaper={vi.fn()} />);
    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('400ms');
    });
  });
});
