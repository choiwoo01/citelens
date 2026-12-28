import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { PaperImportBar } from '@/features/ingestion/components/PaperImportBar';
import type { PaperImportResponse } from '@/features/ingestion/model/ingestionTypes';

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

const CREATED_PAYLOAD = {
  paperId: 77,
  created: true,
  identifierType: 'DOI',
  normalizedIdentifier: '10.1038/s41586-021-03819-2',
  title: 'AlphaFold2',
  publishedYear: 2021,
  venueTier: 'TOP_JOURNAL',
  domainProfile: 'CS_AI',
  documentType: 'RESEARCH_ARTICLE',
  reviewStatus: 'VERIFIED_HIGH',
  citationCount: 25000,
  authorsCount: 34,
  embeddingGenerated: true,
} satisfies PaperImportResponse;

const REUSED_PAYLOAD = {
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
} satisfies PaperImportResponse;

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

  it('renders 201 created banner, invokes onSelectPaper, and clears stale result on blank submit', async () => {
    const onSelectPaper = vi.fn();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify(CREATED_PAYLOAD), { status: 201, headers: { 'Content-Type': 'application/json' } })
    );

    render(<PaperImportBar onSelectPaper={onSelectPaper} />);
    const input = screen.getByLabelText('논문 식별자 입력');
    fireEvent.change(input, { target: { value: '10.1038/s41586-021-03819-2' } });
    fireEvent.click(screen.getByRole('button', { name: '논문 가져오기' }));

    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('신규 적재 (201)');
      expect(screen.getByRole('status').textContent).toContain('AlphaFold2');
      expect(screen.getByRole('status').textContent).toContain('임베딩 생성됨');
    });

    fireEvent.click(screen.getByRole('button', { name: '선택하여 보기' }));
    expect(onSelectPaper).toHaveBeenCalledWith(77);

    // Clearing input and re-submitting must clear stale success banner (F-05)
    fireEvent.change(input, { target: { value: '   ' } });
    fireEvent.click(screen.getByRole('button', { name: '논문 가져오기' }));
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('DOI, arXiv ID');
      expect(screen.queryByRole('status')).toBeNull();
    });
  });

  it('sends generateEmbedding=false when unchecked and renders 200 existing reuse banner', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify(REUSED_PAYLOAD), { status: 200, headers: { 'Content-Type': 'application/json' } })
    );

    render(<PaperImportBar onSelectPaper={vi.fn()} />);
    fireEvent.click(screen.getByLabelText('임베딩 즉시 생성'));
    fireEvent.change(screen.getByLabelText('논문 식별자 입력'), { target: { value: '1706.03762' } });
    fireEvent.click(screen.getByRole('button', { name: '논문 가져오기' }));

    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('기존 논문 재사용 (200)');
      expect(screen.getByRole('status').textContent).toContain('임베딩 미생성');
    });
    const sentBody = JSON.parse(String(fetchSpy.mock.calls[0]?.[1]?.body ?? '{}')) as { generateEmbedding?: boolean };
    expect(sentBody.generateEmbedding).toBe(false);

    fireEvent.click(screen.getByRole('button', { name: '닫기' }));
    expect(screen.queryByRole('status')).toBeNull();
  });

  it('surfaces SSRF_BLOCKED prefix, 400/422/503 ProblemDetail, non-JSON fallback, and ignores unmount abort', async () => {
    let resolveUnmounted!: (r: Response) => void;
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(problemJson(422, 'SSRF_BLOCKED', 'Private network host is forbidden'))
      .mockResolvedValueOnce(problemJson(422, 'UNPROCESSABLE_ENTITY', 'EXCLUDED_NOISE cannot be imported'))
      .mockResolvedValueOnce(problemJson(503, 'EXTERNAL_BUDGET_EXCEEDED', 'OpenAlex daily budget exceeded'))
      .mockResolvedValueOnce(new Response('bad gateway', { status: 502, statusText: 'Bad Gateway' }))
      .mockImplementationOnce(() => new Promise<Response>((res) => { resolveUnmounted = res; }));

    const { unmount } = render(<PaperImportBar onSelectPaper={vi.fn()} />);
    const input = screen.getByLabelText('논문 식별자 입력');
    const submit = screen.getByRole('button', { name: '논문 가져오기' });

    fireEvent.change(input, { target: { value: 'http://169.254.169.254/latest/meta-data/' } });
    fireEvent.click(submit);
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('[보안 정책 차단]');
      expect(screen.getByRole('alert').textContent).toContain('Private network host is forbidden');
    });

    fireEvent.click(submit);
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('EXCLUDED_NOISE'));

    fireEvent.click(submit);
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('budget exceeded'));

    fireEvent.click(submit);
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('HTTP 502'));

    fireEvent.click(submit);
    unmount();
    resolveUnmounted(new Response(JSON.stringify(CREATED_PAYLOAD), { status: 201 }));
    await new Promise((r) => setTimeout(r, 0));
  });
});
