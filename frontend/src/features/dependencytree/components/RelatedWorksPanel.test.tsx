import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { RelatedWorksPanel } from '@/features/dependencytree/components/RelatedWorksPanel';

describe('RelatedWorksPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('handles null paperId, renders hit/miss badges, and selects paper on click', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch');
    const { rerender } = render(<RelatedWorksPanel paperId={null} onSelectPaper={vi.fn()} />);
    expect(fetchSpy).not.toHaveBeenCalled();

    const onSelect = vi.fn();
    fetchSpy.mockResolvedValueOnce(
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
    rerender(<RelatedWorksPanel paperId={10} onSelectPaper={onSelect} />);
    await waitFor(() => {
      expect(screen.getByText('Redis 캐시 HIT')).toBeTruthy();
      expect(screen.getByText('Prior Classic')).toBeTruthy();
      expect(screen.getByText('Derivative Study')).toBeTruthy();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Prior Classic' }));
    expect(onSelect).toHaveBeenCalledWith(1);

    fetchSpy.mockResolvedValueOnce(
      new Response(
        JSON.stringify({ seedPaperId: 11, cacheHit: false, timedOutFallback: false, priorWorks: [], derivativeWorks: [] }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );
    rerender(<RelatedWorksPanel paperId={11} onSelectPaper={onSelect} />);
    await waitFor(() => {
      expect(screen.getByText('DB 집계')).toBeTruthy();
      expect(screen.getAllByText('연관 후보 논문이 없습니다.')).toHaveLength(2);
    });
  });

  it('renders truthful timeout fallback copy and HTTP error alert', async () => {
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({ seedPaperId: 10, cacheHit: false, timedOutFallback: true, priorWorks: [], derivativeWorks: [] }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            type: 'https://citelens.dev/errors/internal_error',
            title: 'Internal server error',
            status: 500,
            detail: 'Server down',
            errorCode: 'INTERNAL_ERROR',
            traceId: 't-rel',
          }),
          { status: 500, headers: { 'Content-Type': 'application/problem+json' } }
        )
      );

    const { rerender } = render(<RelatedWorksPanel paperId={10} onSelectPaper={vi.fn()} />);
    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('400ms');
      expect(screen.getAllByText('타임아웃 강등으로 목록이 생략되었습니다.')).toHaveLength(2);
      expect(screen.queryByText('연관 후보 논문이 없습니다.')).toBeNull();
    });

    rerender(<RelatedWorksPanel paperId={12} onSelectPaper={vi.fn()} />);
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Server down');
    });
    expect(fetchSpy).toHaveBeenCalledTimes(2);
  });
});
