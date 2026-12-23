import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { PaperSearchPanel } from '@/features/paper/components/PaperSearchPanel';

describe('PaperSearchPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('defaults to CS_AI with peerReviewedOnly=true and renders trust badge and FWCI', async () => {
    const onSelect = vi.fn();
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          items: [
            {
              paperId: 101,
              title: 'Attention Is All You Need',
              publishedYear: 2017,
              venueRaw: 'NeurIPS',
              venueTier: 'TOP_CONF',
              domainProfile: 'CS_AI',
              documentType: 'CONFERENCE_MAIN',
              reviewStatus: 'VERIFIED_HIGH',
              fwci: 12.5,
              citedByPercentile: 99,
              topics: ['Transformers'],
              retractionReason: null,
              categories: ['cs.CL'],
              hasCode: true,
              primaryRepoUrl: 'https://github.com/example/transformer',
              isOpenAccess: true,
              citationCount: 100000,
              influentialCitations: 18000,
              citationAcceleration: 42.5,
            },
          ],
          nextCursor: null,
          hasNext: false,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<PaperSearchPanel selectedPaperId={null} onSelectPaper={onSelect} />);
    fireEvent.change(screen.getByLabelText('키워드 검색'), { target: { value: 'attention' } });
    fireEvent.click(screen.getByRole('button', { name: '검색' }));

    await waitFor(() => {
      expect(screen.getByText('Attention Is All You Need')).toBeTruthy();
      expect(screen.getByText('최상위 검증')).toBeTruthy();
      expect(screen.getByText(/FWCI 12\.50/)).toBeTruthy();
    });
    const calledUrl = String(fetchSpy.mock.calls[0]?.[0] ?? '');
    expect(calledUrl).toContain('peerReviewedOnly=true');
    expect(calledUrl).toContain('domainProfile=CS_AI');
    expect(calledUrl).toContain('sortBy=FWCI');

    fireEvent.click(screen.getByText('Attention Is All You Need'));
    expect(onSelect).toHaveBeenCalledWith(101);
  });

  it('allows toggling off strict peer-review filter', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify({ items: [], nextCursor: null, hasNext: false }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );

    render(<PaperSearchPanel selectedPaperId={null} onSelectPaper={vi.fn()} />);
    fireEvent.click(screen.getByLabelText('동료심사 논문만 보기'));
    fireEvent.click(screen.getByRole('button', { name: '검색' }));

    await waitFor(() => expect(fetchSpy).toHaveBeenCalledTimes(1));
    expect(String(fetchSpy.mock.calls[0]?.[0] ?? '')).toContain('peerReviewedOnly=false');
  });

  it('sends hybrid=true and renders HYBRID_RRF mode badge', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify({ items: [], nextCursor: null, hasNext: false, searchMode: 'HYBRID_RRF' }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );

    render(<PaperSearchPanel selectedPaperId={null} onSelectPaper={vi.fn()} />);
    fireEvent.change(screen.getByLabelText('키워드 검색'), { target: { value: 'sub-quadratic memory' } });
    fireEvent.click(screen.getByLabelText('의미 하이브리드 (RRF)'));
    fireEvent.click(screen.getByRole('button', { name: '검색' }));

    await waitFor(() => {
      expect(screen.getByText('하이브리드 RRF')).toBeTruthy();
    });
    expect(String(fetchSpy.mock.calls[0]?.[0] ?? '')).toContain('hybrid=true');
  });
});
