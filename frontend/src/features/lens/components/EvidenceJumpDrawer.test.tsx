import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { EvidenceJumpDrawer } from '@/features/lens/components/EvidenceJumpDrawer';

describe('EvidenceJumpDrawer', () => {
  afterEach(() => cleanup());

  it('renders context neighbors, highlighted quote, safe OA link, and closes on Escape/backdrop', () => {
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

    const dialog = screen.getByRole('dialog', { name: '원문 근거 상세 보기' });
    expect(screen.getByText('Previous method sentence.')).toBeTruthy();
    expect(screen.getByText('Our sparse router cuts FLOPs by half.').tagName).toBe('MARK');
    expect(screen.getByText('Next method sentence.')).toBeTruthy();
    const link = screen.getByRole('link', { name: /오픈액세스 원문 열기/ }) as HTMLAnchorElement;
    expect(link.getAttribute('href')).toBe('https://arxiv.org/pdf/2401.00001.pdf');
    expect(link.getAttribute('rel')).toContain('noopener');
    expect(link.getAttribute('rel')).toContain('noreferrer');
    expect(document.activeElement).toBe(screen.getByRole('button', { name: '근거 드로어 닫기' }));

    fireEvent.click(dialog);
    expect(onClose).not.toHaveBeenCalled();
    fireEvent.click(dialog.parentElement!);
    expect(onClose).toHaveBeenCalledTimes(1);

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(2);
  });

  it('allows http/uppercase HTTPS and blocks unsafe URLs and control chars', () => {
    for (const okUrl of ['http://example.org/p.pdf', 'HTTPS://example.org/p.pdf']) {
      render(
        <EvidenceJumpDrawer
          axisLabel="FRAMING"
          evidence={{ sectionTitle: 'Method', sentenceId: 'sec2_s01', verbatimQuote: 'Q', matchScore: 0.95, oaSourceUrl: okUrl }}
          onClose={vi.fn()}
        />
      );
      expect(screen.getByRole('link')).toBeTruthy();
      cleanup();
    }
    for (const badUrl of [
      'javascript:alert(1)', 'data:text/html,hi', 'vbscript:msgbox(1)',
      'https://user:pass@evil.com/a', 'https://user@evil.com/a', 'https://:pass@evil.com/a',
      'https://evil.com/a\n', 'https://evil.com/a\r', 'https://evil.com/\ta', 'https://',
    ]) {
      render(
        <EvidenceJumpDrawer
          axisLabel="FRAMING"
          evidence={{ sectionTitle: 'Method', sentenceId: 'sec2_s01', verbatimQuote: 'Quote', matchScore: 0.95, oaSourceUrl: badUrl }}
          onClose={vi.fn()}
        />
      );
      expect(screen.queryByRole('link')).toBeNull();
      cleanup();
    }
  });

  it('handles null evidence, boundary sentence without neighbors, and cleans Escape listener on unmount', () => {
    const onClose = vi.fn();
    const { unmount } = render(<EvidenceJumpDrawer axisLabel="FRAMING" evidence={null} onClose={onClose} />);
    expect(screen.queryByRole('dialog')).toBeNull();
    unmount();

    const r = render(
      <EvidenceJumpDrawer
        axisLabel="FRAMING"
        evidence={{ sectionTitle: 'Intro', sentenceId: 'sec1_s01', verbatimQuote: 'Solo sentence.', matchScore: 0.92, oaSourceUrl: null }}
        onClose={onClose}
      />
    );
    expect(screen.getByText(/동일 섹션 내 인접 문맥이 없는 경계 문장/)).toBeTruthy();
    expect(screen.getByText(/제공된 안전 오픈액세스 원문 링크가 없습니다/)).toBeTruthy();
    r.unmount();
    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).not.toHaveBeenCalled();
  });
});
