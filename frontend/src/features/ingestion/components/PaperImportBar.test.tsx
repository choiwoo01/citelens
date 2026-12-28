import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { PaperImportBar } from '@/features/ingestion/components/PaperImportBar';

function problemJson(status: number, errorCode: string, detail: string) {
  return new Response(
    JSON.stringify({
      type: `https://citelens.dev/errors/${errorCode.toLowerCase()}`,
      title: errorCode,
      status,
      detail,
      errorCode,
      traceId: 'trace-import',
    }),
    { status, headers: { 'Content-Type': 'application/problem+json' } }
  );
}

describe('PaperImportBar', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('validates empty input without calling fetch', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch');
    render(<PaperImportBar onSelectPaper={vi.fn()} />);

    fireEvent.click(screen.getByRole('button', { name: '논문 가져오기' }));
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('DOI, arXiv ID');
    });
    expect(fetchSpy).not.toHaveBeenCalled();
  });

  it('renders 201 created banner and invokes onSelectPaper', async () => {
    const onSelectPaper = vi.fn();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          paperId: 77,
          created: true,
          identifierType: 'DOI',
          normalizedIdentifier: '10.1038/s41586-021-03819-2',
          title: 'AlphaFold2',
          publishedYear: 2021,
          venueTier: 'TOP_JOURNAL',
          domainProfile: 'CS_AI',
          documentType: 'JOURNAL_ARTICLE',
          reviewStatus: 'VERIFIED_HIGH',
          citationCount: 25000,
          authorsCount: 34,
          embeddingGenerated: true,
        }),
        { status: 201, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<PaperImportBar onSelectPaper={onSelectPaper} />);
    fireEvent.change(screen.getByLabelText('논문 식별자 입력'), {
      target: { value: '10.1038/s41586-021-03819-2' },
    });
    fireEvent.click(screen.getByRole('button', { name: '논문 가져오기' }));

    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('신규 적재 (201)');
      expect(screen.getByRole('status').textContent).toContain('AlphaFold2');
      expect(screen.getByRole('status').textContent).toContain('임베딩 생성됨');
    });

    fireEvent.click(screen.getByRole('button', { name: '선택하여 보기' }));
    expect(onSelectPaper).toHaveBeenCalledWith(77);
  });

  it('renders 200 existing reuse banner and clears result', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          paperId: 4,
          created: false,
          identifierType: 'ARXIV',
          normalizedIdentifier: '1706.03762',
          title: 'Attention Is All You Need',
          publishedYear: 2017,
          venueTier: 'TOP_CONF',
          domainProfile: 'CS_AI',
          documentType: 'CONFERENCE_MAIN',
          reviewStatus: 'VERIFIED_HIGH',
          citationCount: 120000,
          authorsCount: 8,
          embeddingGenerated: false,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<PaperImportBar onSelectPaper={vi.fn()} />);
    fireEvent.change(screen.getByLabelText('논문 식별자 입력'), {
      target: { value: '1706.03762' },
    });
    fireEvent.click(screen.getByRole('button', { name: '논문 가져오기' }));

    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('기존 논문 재사용 (200)');
      expect(screen.getByRole('status').textContent).toContain('임베딩 미생성');
    });

    fireEvent.click(screen.getByRole('button', { name: '닫기' }));
    expect(screen.queryByRole('status')).toBeNull();
  });

  it('shows SSRF policy prefix when backend returns 422 SSRF_BLOCKED', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      problemJson(422, 'SSRF_BLOCKED', 'Private network host is forbidden')
    );

    render(<PaperImportBar onSelectPaper={vi.fn()} />);
    fireEvent.change(screen.getByLabelText('논문 식별자 입력'), {
      target: { value: 'http://169.254.169.254/latest/meta-data/' },
    });
    fireEvent.click(screen.getByRole('button', { name: '논문 가져오기' }));

    await waitFor(() => {
      const alert = screen.getByRole('alert');
      expect(alert.textContent).toContain('[보안 정책 차단]');
      expect(alert.textContent).toContain('Private network host is forbidden');
    });
  });
});
