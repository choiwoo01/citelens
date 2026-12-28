import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { EvidenceJumpDrawer } from '@/features/lens/components/EvidenceJumpDrawer';

describe('EvidenceJumpDrawer', () => {
  afterEach(() => cleanup());

  it('renders context neighbors, highlighted quote, safe OA link, and closes on Escape', () => {
    const onClose = vi.fn();
    render(
      <EvidenceJumpDrawer
        axisLabel="1. 문제 재정의 (FRAMING)"
        evidence={{
          sectionTitle: 'Method',
          sentenceId: 'sec2_s02',
          verbatimQuote: 'Our sparse router cuts FLOPs by half.',
          matchScore: 0.96,
          contextBefore: 'Previous method sentence.',
          contextAfter: 'Next method sentence.',
          oaSourceUrl: 'https://arxiv.org/pdf/2401.00001.pdf',
        }}
        onClose={onClose}
      />
    );

    expect(screen.getByRole('dialog', { name: '원문 근거 상세 보기' })).toBeTruthy();
    expect(screen.getByText('Previous method sentence.')).toBeTruthy();
    expect(screen.getByText('Our sparse router cuts FLOPs by half.').tagName).toBe('MARK');
    expect(screen.getByText('Next method sentence.')).toBeTruthy();
    const link = screen.getByRole('link', { name: /오픈액세스 원문 열기/ }) as HTMLAnchorElement;
    expect(link.getAttribute('href')).toBe('https://arxiv.org/pdf/2401.00001.pdf');
    expect(link.getAttribute('rel')).toContain('noopener');
    expect(link.getAttribute('rel')).toContain('noreferrer');

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('blocks javascript, data, and userinfo URLs', () => {
    for (const badUrl of ['javascript:alert(1)', 'data:text/html,hi', 'https://user:pass@evil.com/a']) {
      render(
        <EvidenceJumpDrawer
          axisLabel="FRAMING"
          evidence={{
            sectionTitle: 'Method',
            sentenceId: 'sec2_s01',
            verbatimQuote: 'Quote',
            matchScore: 0.95,
            oaSourceUrl: badUrl,
          }}
          onClose={vi.fn()}
        />
      );
      expect(screen.queryByRole('link')).toBeNull();
      cleanup();
    }
  });
});
