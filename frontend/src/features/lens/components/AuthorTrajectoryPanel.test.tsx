import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthorTrajectoryPanel } from '@/features/lens/components/AuthorTrajectoryPanel';
import type {
  AuthorTrajectoryResponse,
  PaperAuthorsResponse,
} from '@/features/lens/model/diffAndTrajectoryTypes';

function authorsJson(paperId: number, authorId = 'A123456') {
  const payload = {
    paperId,
    authors: [
      {
        openAlexAuthorId: authorId,
        displayName: 'Tri Dao',
        orcid: null,
        authorPosition: 1,
        corresponding: true,
        peerReviewedPaperCount: 4,
        analyzedPaperCount: 3,
      },
      {
        openAlexAuthorId: 'A777777',
        displayName: 'Albert Gu',
        orcid: null,
        authorPosition: 2,
        corresponding: false,
        peerReviewedPaperCount: 3,
        analyzedPaperCount: 2,
      },
    ],
  } satisfies PaperAuthorsResponse;
  return new Response(JSON.stringify(payload), { status: 200, headers: { 'Content-Type': 'application/json' } });
}

function trajectoryJson(stale = true) {
  const payload = {
    author: {
      openAlexAuthorId: 'A123456',
      displayName: 'Tri Dao',
      orcid: null,
      peerReviewedPaperCount: 4,
      analyzedPaperCount: 3,
    },
    promptVersion: 'author-trajectory-v1.0',
    schemaVersion: 1,
    sourceFingerprint: 'fp-1',
    stale,
    modelName: 'gemini-helium',
    overallEvolution: 'IO-aware 알고리즘에서 상태공간 모델로 확장',
    papers: [
      { paperId: 10, title: 'FlashAttention', publishedYear: 2022, venueRaw: 'NeurIPS', citationCount: 5000, sourceMode: 'FULL_TEXT_VERIFIED', lensCreatedAt: '2026-12-28T00:00:00Z' },
      { paperId: 11, title: 'Mamba', publishedYear: 2024, venueRaw: 'COLM', citationCount: 3000, sourceMode: 'ABSTRACT_ONLY', lensCreatedAt: '2026-12-28T00:00:00Z' },
    ],
    shifts: [
      {
        fromPaperId: 10,
        toPaperId: 11,
        axis: 'FRAMING',
        shiftSummary: '정확 어텐션 최적화에서 선형 시퀀스 모델링으로 전환',
        verificationStatus: 'VERIFIED',
        evidenceRefs: [{ paperId: 10, sentenceId: 'sec1_s3', verbatimQuote: 'IO-aware tiling reduces HBM accesses.', verified: true }],
      },
      {
        fromPaperId: 10,
        toPaperId: 11,
        axis: 'LIMITATIONS',
        shiftSummary: '미검증 전환 항목',
        verificationStatus: 'OMITTED_UNVERIFIED',
        evidenceRefs: [],
      },
    ],
    omittedShiftCount: 1,
    promptTokens: 410,
    completionTokens: 200,
    createdAt: '2026-12-28T00:00:00Z',
  } satisfies AuthorTrajectoryResponse;
  return new Response(JSON.stringify(payload), { status: 200, headers: { 'Content-Type': 'application/json' } });
}

function problemResponse(status: number, errorCode: string, detail: string) {
  return new Response(
    JSON.stringify({
      type: `https://citelens.dev/errors/${errorCode.toLowerCase()}`,
      title: errorCode,
      status,
      detail,
      errorCode,
      traceId: `t-${status}`,
    }),
    { status, headers: { 'Content-Type': 'application/problem+json' } }
  );
}

describe('AuthorTrajectoryPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('handles 204 empty trajectory, generates timeline, sends forceRefresh=true, switches authors, and selects paper chips', async () => {
    const onSelectPaper = vi.fn();
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation((input, init) => {
      const url = String(input);
      const method = init?.method ?? 'GET';
      if (url.includes('/api/v1/papers/10/authors')) return Promise.resolve(authorsJson(10));
      if (url.includes('/api/v1/authors/A123456/trajectory?allowEmpty=true')) {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (url.includes('/api/v1/authors/A777777/trajectory?allowEmpty=true')) {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (url.includes('/api/v1/authors/A123456/trajectory/jobs') && method === 'POST') {
        return Promise.resolve(trajectoryJson(true));
      }
      return Promise.resolve(new Response(null, { status: 404 }));
    });

    render(<AuthorTrajectoryPanel paperId={10} onSelectPaper={onSelectPaper} />);
    await waitFor(() => {
      expect(screen.getByRole('button', { name: 'Tri Dao (3/4)' })).toBeTruthy();
      expect(screen.getByRole('button', { name: '궤적 생성' })).toBeTruthy();
    });

    fireEvent.click(screen.getByRole('button', { name: '궤적 생성' }));
    await waitFor(() => {
      expect(screen.getByText('갱신 필요 (Stale)')).toBeTruthy();
      expect(screen.getByText('미검증 제외 1건')).toBeTruthy();
      expect(screen.getByText('VERIFIED')).toBeTruthy();
      expect(screen.getByText('OMITTED_UNVERIFIED')).toBeTruthy();
      expect(screen.getByText(/IO-aware tiling reduces HBM accesses/)).toBeTruthy();
    });

    fireEvent.click(screen.getByRole('button', { name: '궤적 갱신' }));
    await waitFor(() => {
      const refreshCall = fetchSpy.mock.calls.filter(
        ([url, init]) => String(url).includes('/trajectory/jobs') && init?.method === 'POST'
      )[1];
      expect(JSON.parse(String(refreshCall?.[1]?.body ?? '{}'))).toEqual({ forceRefresh: true });
    });

    fireEvent.click(screen.getByRole('button', { name: /2022 · #10 FlashAttention/ }));
    expect(onSelectPaper).toHaveBeenCalledWith(10);

    fireEvent.click(screen.getByRole('button', { name: 'Albert Gu (2/3)' }));
    await waitFor(() => {
      expect(screen.getByText(/A777777/)).toBeTruthy();
    });
  });

  it('validates blank manual input, supports re-lookup, and surfaces 409/422/503 errors', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation((input, init) => {
      const url = String(input);
      if (url.includes('/api/v1/authors/A999/trajectory?allowEmpty=true')) {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (url.includes('/api/v1/authors/A999/trajectory/jobs') && init?.method === 'POST') {
        const jobCalls = fetchSpy.mock.calls.filter(([u]) => String(u).includes('/trajectory/jobs')).length;
        if (jobCalls === 1) return Promise.resolve(problemResponse(409, 'CONFLICT', 'Trajectory generation in progress'));
        if (jobCalls === 2) return Promise.resolve(problemResponse(422, 'UNPROCESSABLE_ENTITY', 'At least 2 analyzed peer-reviewed papers are required'));
        return Promise.resolve(problemResponse(503, 'EXTERNAL_BUDGET_EXCEEDED', 'Gemini monthly budget exceeded'));
      }
      return Promise.resolve(new Response(null, { status: 404 }));
    });

    render(<AuthorTrajectoryPanel paperId={null} onSelectPaper={vi.fn()} />);
    fireEvent.click(screen.getByRole('button', { name: '저자 조회' }));
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('OpenAlex Author ID를 입력하세요'));

    fireEvent.change(screen.getByLabelText('OpenAlex Author ID 입력'), { target: { value: 'A999' } });
    fireEvent.click(screen.getByRole('button', { name: '저자 조회' }));
    await waitFor(() => expect(screen.getByRole('button', { name: '궤적 생성' })).toBeTruthy());

    // Manual re-lookup of the same author triggers selectNonce fetch
    fireEvent.click(screen.getByRole('button', { name: '저자 조회' }));
    await waitFor(() => {
      const getCalls = fetchSpy.mock.calls.filter(([u]) => String(u).includes('/authors/A999/trajectory?allowEmpty=true'));
      expect(getCalls.length).toBeGreaterThanOrEqual(2);
    });

    fireEvent.click(screen.getByRole('button', { name: '궤적 생성' }));
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('Trajectory generation in progress'));

    fireEvent.click(screen.getByRole('button', { name: '궤적 생성' }));
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('At least 2 analyzed peer-reviewed papers are required'));

    fireEvent.click(screen.getByRole('button', { name: '궤적 생성' }));
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('Gemini monthly budget exceeded'));
  });

  it('resets loading flags cleanly when paperId changes mid-generation', async () => {
    let resolveGenerate!: (r: Response) => void;
    vi.spyOn(globalThis, 'fetch').mockImplementation((input, init) => {
      const url = String(input);
      if (url.includes('/api/v1/papers/10/authors')) return Promise.resolve(authorsJson(10));
      if (url.includes('/api/v1/papers/20/authors')) {
        return Promise.resolve(
          new Response(JSON.stringify({ paperId: 20, authors: [] } satisfies PaperAuthorsResponse), { status: 200, headers: { 'Content-Type': 'application/json' } })
        );
      }
      if (url.includes('/api/v1/authors/A123456/trajectory?allowEmpty=true')) {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (url.includes('/api/v1/authors/A123456/trajectory/jobs') && init?.method === 'POST') {
        return new Promise<Response>((res) => { resolveGenerate = res; });
      }
      return Promise.resolve(new Response(null, { status: 404 }));
    });

    const { rerender, container } = render(<AuthorTrajectoryPanel paperId={10} onSelectPaper={vi.fn()} />);
    await waitFor(() => expect(screen.getByRole('button', { name: '궤적 생성' })).toBeTruthy());

    fireEvent.click(screen.getByRole('button', { name: '궤적 생성' }));
    await waitFor(() => expect(container.querySelector('.cl-loading-bar')).toBeTruthy());

    rerender(<AuthorTrajectoryPanel paperId={20} onSelectPaper={vi.fn()} />);
    await waitFor(() => {
      expect(screen.getByText(/이 논문에 등록된 저자 정보가 없습니다/)).toBeTruthy();
      expect(container.querySelector('.cl-loading-bar')).toBeNull();
    });

    resolveGenerate(trajectoryJson(false));
    await new Promise((r) => setTimeout(r, 0));
    expect(screen.queryByText(/IO-aware 알고리즘/)).toBeNull();
  });
});
