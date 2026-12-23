import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { PaperSearchPanel } from '@/features/paper/components/PaperSearchPanel';

describe('PaperSearchPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('submits filter search and selects a paper item', async () => {
    const onSelect = vi.fn();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          items: [
            {
              paperId: 101,
              title: 'Attention Is All You Need',
              publishedYear: 2017,
              venueRaw: 'NeurIPS',
              venueTier: 'TOP_CONF',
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
    });
    fireEvent.click(screen.getByText('Attention Is All You Need'));
    expect(onSelect).toHaveBeenCalledWith(101);
  });
});
