import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { DiffLensPanel } from '@/features/lens/components/DiffLensPanel';
import type { DiffLensResponse } from '@/features/lens/model/diffAndTrajectoryTypes';

const TWO_ITEMS = [
  { paperId: 1, title: 'Transformer Foundations' },
  { paperId: 2, title: 'FlashAttention' },
];

const THREE_ITEMS = [
  ...TWO_ITEMS,
  { paperId: 3, title: 'PagedAttention' },
];

const FIVE_ITEMS = [
  ...THREE_ITEMS,
  { paperId: 4, title: 'Ring Attention' },
  { paperId: 5, title: 'Speculative Decoding' },
];

function diffPayload(overrides?: Partial<DiffLensResponse>): DiffLensResponse {
  return {
    comparisonHash: 'abc123',
    papers: [
      { paperId: 1, title: 'Transformer Foundations', publishedYear: 2017, venueRaw: 'NeurIPS', reviewStatus: 'VERIFIED_HIGH', lensAvailable: true, sourceMode: 'FULL_TEXT_VERIFIED', lensCreatedAt: '2026-12-28T00:00:00Z' },
      { paperId: 2, title: 'FlashAttention', publishedYear: 2022, venueRaw: 'NeurIPS', reviewStatus: 'VERIFIED_HIGH', lensAvailable: false, sourceMode: null, lensCreatedAt: null },
    ],
    matrix: [
      {
        axis: 'FRAMING',
        cells: [
          {
            paperId: 1,
            available: true,
            sourceMode: 'FULL_TEXT_VERIFIED',
            status: 'VERIFIED',
            headline: '순환 없는 어텐션',
            detail: '병렬화 극대화',
            evidence: [
              { sectionTitle: 'Intro', sentenceId: 'sec0_s1', verbatimQuote: 'Attention is all you need.', matchScore: 0.99 },
            ],
          },
          { paperId: 2, available: false, sourceMode: null, status: 'MISSING', headline: null, detail: null, evidence: [] },
        ],
      },
      {
        axis: 'LIMITATIONS',
        cells: [
          { paperId: 1, available: true, sourceMode: 'FULL_TEXT_VERIFIED', status: 'OMITTED_UNVERIFIED', headline: null, detail: null, evidence: [] },
          { paperId: 2, available: false, sourceMode: null, status: 'MISSING', headline: null, detail: null, evidence: [] },
        ],
      },
    ],
    missingLensPaperIds: [2],
    skippedEnqueuePaperIds: [],
    enqueuedJobs: [],
    synthesis: null,
    ...overrides,
  } satisfies DiffLensResponse;
}

describe('DiffLensPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('disables compare actions under 2 papers, hides add-current at cap=5, and triggers callbacks', () => {
    const onRemovePaper = vi.fn();
    const onClear = vi.fn();
    const onSelectPaper = vi.fn();
    const { rerender } = render(
      <DiffLensPanel
        compareItems={[{ paperId: 1, title: 'Solo Paper' }]}
        selectedPaperId={2}
        onAddCurrentPaper={vi.fn()}
        onRemovePaper={onRemovePaper}
        onClear={onClear}
        onSelectPaper={onSelectPaper}
      />
    );

    expect((screen.getByRole('button', { name: '5축 매트릭스 비교 (0-LLM)' }) as HTMLButtonElement).disabled).toBe(true);
    expect(screen.getByRole('button', { name: '+ 현재 논문 추가 (#2)' })).toBeTruthy();

    fireEvent.click(screen.getByRole('button', { name: '#1 Solo Paper' }));
    expect(onSelectPaper).toHaveBeenCalledWith(1);
    fireEvent.click(screen.getByRole('button', { name: '비교에서 제거 #1' }));
    expect(onRemovePaper).toHaveBeenCalledWith(1);
    fireEvent.click(screen.getByRole('button', { name: '비우기' }));
    expect(onClear).toHaveBeenCalledTimes(1);

    rerender(
      <DiffLensPanel
        compareItems={FIVE_ITEMS}
        selectedPaperId={99}
        onAddCurrentPaper={vi.fn()}
        onRemovePaper={onRemovePaper}
        onClear={onClear}
        onSelectPaper={onSelectPaper}
      />
    );
    expect(screen.queryByRole('button', { name: /\+ 현재 논문 추가/ })).toBeNull();
  });

  it('renders matrix, synthesis cacheHit/miss badges, skipped-only enqueue notice, and alreadyCompleted split', async () => {
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(JSON.stringify(diffPayload()), { status: 200, headers: { 'Content-Type': 'application/json' } })
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify(
            diffPayload({
              synthesis: {
                comparisonHash: 'abc123',
                promptVersion: 'diff-lens-v1.0',
                schemaVersion: 1,
                modelName: 'gemini-helium',
                executiveSummary: '메모리 IO 최적화 계보로 수렴합니다.',
                consensus: [{ axis: 'FRAMING', summary: '병렬성 강조', citedPaperIds: [1, 2] }],
                conflicts: [],
                researchGaps: [{ axis: 'LIMITATIONS', summary: '장문맥 비용 검증 부족', citedPaperIds: [1] }],
                cacheHit: true,
                promptTokens: 320,
                completionTokens: 180,
                createdAt: '2026-12-28T00:00:00Z',
              },
            })
          ),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify(
            diffPayload({
              synthesis: {
                comparisonHash: 'abc123',
                promptVersion: 'diff-lens-v1.0',
                schemaVersion: 1,
                modelName: 'gemini-helium',
                executiveSummary: '신규 종합 결과입니다.',
                consensus: [],
                conflicts: [],
                researchGaps: [],
                cacheHit: false,
                promptTokens: 300,
                completionTokens: 150,
                createdAt: '2026-12-28T00:00:00Z',
              },
            })
          ),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify(
            diffPayload({
              enqueuedJobs: [],
              skippedEnqueuePaperIds: [9],
            })
          ),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify(
            diffPayload({
              enqueuedJobs: [
                { paperId: 2, jobId: 'job-2', status: 'PENDING', alreadyCompleted: false },
                { paperId: 1, jobId: 'job-1', status: 'DONE', alreadyCompleted: true },
              ],
              skippedEnqueuePaperIds: [9],
            })
          ),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

    render(
      <DiffLensPanel
        compareItems={TWO_ITEMS}
        selectedPaperId={1}
        onRemovePaper={vi.fn()}
        onClear={vi.fn()}
        onSelectPaper={vi.fn()}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: '5축 매트릭스 비교 (0-LLM)' }));
    await waitFor(() => {
      expect(screen.getByText('순환 없는 어텐션')).toBeTruthy();
      expect(screen.getByText('근거 1건')).toBeTruthy();
      expect(screen.getByText('미검증 제외')).toBeTruthy();
      expect(screen.getAllByText('미분석 (Outbox 큐잉 필요)')).toHaveLength(2);
    });

    fireEvent.click(screen.getByRole('button', { name: '합의·상충·연구 공백 종합' }));
    await waitFor(() => expect(screen.getByText('SHA-256 캐시 HIT · gemini-helium')).toBeTruthy());

    fireEvent.click(screen.getByRole('button', { name: '합의·상충·연구 공백 종합' }));
    await waitFor(() => expect(screen.getByText('신규 생성 · gemini-helium')).toBeTruthy());

    // F-01: skippedEnqueuePaperIds-only response must still render status alert
    fireEvent.click(screen.getByRole('button', { name: '미분석 논문 일괄 큐잉' }));
    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('큐잉 제외 논문(프리프린트 등): 9');
    });

    fireEvent.click(screen.getByRole('button', { name: '미분석 논문 일괄 큐잉' }));
    await waitFor(() => {
      const status = screen.getByRole('status').textContent ?? '';
      expect(status).toContain('미분석 논문 1건');
      expect(status).toContain('이미 분석 완료된 논문 1건');
    });
    expect(fetchSpy).toHaveBeenCalledTimes(5);
  });

  it('shows 409/422/503 ProblemDetail alerts and ignores aborted late responses when basket changes', async () => {
    let resolveLate!: (r: Response) => void;
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            type: 'https://citelens.dev/errors/conflict',
            title: 'Conflict',
            status: 409,
            detail: 'Diff synthesis already running',
            errorCode: 'CONFLICT',
            traceId: 't-409',
          }),
          { status: 409, headers: { 'Content-Type': 'application/problem+json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            type: 'https://citelens.dev/errors/unprocessable_entity',
            title: 'Unprocessable entity',
            status: 422,
            detail: 'RETRACTED papers cannot be compared',
            errorCode: 'UNPROCESSABLE_ENTITY',
            traceId: 't-diff',
          }),
          { status: 422, headers: { 'Content-Type': 'application/problem+json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            type: 'https://citelens.dev/errors/external_budget_exceeded',
            title: 'Service unavailable',
            status: 503,
            detail: 'Gemini monthly budget exceeded',
            errorCode: 'EXTERNAL_BUDGET_EXCEEDED',
            traceId: 't-503',
          }),
          { status: 503, headers: { 'Content-Type': 'application/problem+json' } }
        )
      )
      .mockImplementationOnce(() => new Promise<Response>((res) => { resolveLate = res; }));

    const { rerender } = render(
      <DiffLensPanel
        compareItems={TWO_ITEMS}
        selectedPaperId={1}
        onRemovePaper={vi.fn()}
        onClear={vi.fn()}
        onSelectPaper={vi.fn()}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: '합의·상충·연구 공백 종합' }));
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('Diff synthesis already running'));

    fireEvent.click(screen.getByRole('button', { name: '5축 매트릭스 비교 (0-LLM)' }));
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('RETRACTED papers cannot be compared'));

    fireEvent.click(screen.getByRole('button', { name: '합의·상충·연구 공백 종합' }));
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('Gemini monthly budget exceeded'));

    fireEvent.click(screen.getByRole('button', { name: '5축 매트릭스 비교 (0-LLM)' }));
    rerender(
      <DiffLensPanel
        compareItems={THREE_ITEMS}
        selectedPaperId={1}
        onRemovePaper={vi.fn()}
        onClear={vi.fn()}
        onSelectPaper={vi.fn()}
      />
    );
    resolveLate(
      new Response(JSON.stringify(diffPayload()), { status: 200, headers: { 'Content-Type': 'application/json' } })
    );
    await new Promise((r) => setTimeout(r, 0));
    expect(screen.queryByText('순환 없는 어텐션')).toBeNull();
  });
});
