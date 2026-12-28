import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthorTrajectoryPanel } from '@/features/lens/components/AuthorTrajectoryPanel';

function authorsJson(paperId: number, authorId = 'A123456') {
  return new Response(
    JSON.stringify({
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
      ],
    }),
    { status: 200, headers: { 'Content-Type': 'application/json' } }
  );
}

function trajectoryJson(stale = true) {
  return new Response(
    JSON.stringify({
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
          evidenceRefs: [{ paperId: 10, sentenceId: 's3', verbatimQuote: 'IO-aware tiling reduces HBM accesses.', verified: true }],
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
    }),
    { status: 200, headers: { 'Content-Type': 'application/json' } }
  );
}

describe('AuthorTrajectoryPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('handles 204 empty trajectory, generates timeline with verified/omitted/stale badges, and selects paper chips', async () => {
    const onSelectPaper = vi.fn();
    vi.spyOn(globalThis, 'fetch').mockImplementation((input, init) => {
      const url = String(input);
      const method = init?.method ?? 'GET';
      if (url.includes('/api/v1/papers/10/authors')) return Promise.resolve(authorsJson(10));
      if (url.includes('/api/v1/authors/A123456/trajectory?allowEmpty=true')) {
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

    fireEvent.click(screen.getByRole('button', { name: /2022 · #10 FlashAttention/ }));
    expect(onSelectPaper).toHaveBeenCalledWith(10);
  });

  it('supports manual author lookup and surfaces 422 insufficient lenses error', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation((input, init) => {
      const url = String(input);
      if (url.includes('/api/v1/authors/A999/trajectory?allowEmpty=true')) {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (url.includes('/api/v1/authors/A999/trajectory/jobs') && init?.method === 'POST') {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              type: 'https://citelens.dev/errors/unprocessable_entity',
              title: 'Unprocessable entity',
              status: 422,
              detail: 'At least 2 analyzed peer-reviewed papers are required',
              errorCode: 'UNPROCESSABLE_ENTITY',
              traceId: 't-traj',
            }),
            { status: 422, headers: { 'Content-Type': 'application/problem+json' } }
          )
        );
      }
      return Promise.resolve(new Response(null, { status: 404 }));
    });

    render(<AuthorTrajectoryPanel paperId={null} onSelectPaper={vi.fn()} />);
    fireEvent.change(screen.getByLabelText('OpenAlex Author ID 입력'), { target: { value: 'A999' } });
    fireEvent.click(screen.getByRole('button', { name: '저자 조회' }));

    await waitFor(() => expect(screen.getByRole('button', { name: '궤적 생성' })).toBeTruthy());
    fireEvent.click(screen.getByRole('button', { name: '궤적 생성' }));
    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('At least 2 analyzed peer-reviewed papers are required');
    });
  });

  it('resets loading flags cleanly when paperId changes mid-generation', async () => {
    let resolveGenerate!: (r: Response) => void;
    vi.spyOn(globalThis, 'fetch').mockImplementation((input, init) => {
      const url = String(input);
      if (url.includes('/api/v1/papers/10/authors')) return Promise.resolve(authorsJson(10));
      if (url.includes('/api/v1/papers/20/authors')) {
        return Promise.resolve(
          new Response(JSON.stringify({ paperId: 20, authors: [] }), { status: 200, headers: { 'Content-Type': 'application/json' } })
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
