import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { PaperLensPanel } from '@/features/lens/components/PaperLensPanel';

describe('PaperLensPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('renders ABSTRACT_ONLY badge and 5-axis perspectives when loaded', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          paperId: 101,
          sourceMode: 'ABSTRACT_ONLY',
          schemaVersion: 1,
          promptVersion: 'lens-v1.0',
          modelName: 'gemini-helium',
          axes: {
            FRAMING: { status: 'VERIFIED', headline: '순환 없는 병렬 어텐션 재정의', evidence: [] },
            ASSUMPTIONS: { status: 'VERIFIED', headline: '장거리 의존성 포착 가정', evidence: [] },
            POSITIONING: { status: 'VERIFIED', differentiation: 'RNN 순차 병목 제거', evidence: [] },
            TRADEOFFS: { status: 'VERIFIED', gain: '병렬 학습 속도 극대화', evidence: [] },
            LIMITATIONS: { status: 'VERIFIED', boundary: '이차 메모리 복잡도', evidence: [] },
          },
          omittedAxes: [],
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<PaperLensPanel paperId={101} />);
    await waitFor(() => {
      expect(screen.getByText(/ABSTRACT_ONLY/)).toBeTruthy();
      expect(screen.getByText(/gemini-helium/)).toBeTruthy();
      expect(screen.getByText('순환 없는 병렬 어텐션 재정의')).toBeTruthy();
    });
  });

  it('enqueues async FULL_TEXT job, polls status, and displays verified quotes and omitted badge', async () => {
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(new Response(JSON.stringify({ errorCode: 'PAPER_NOT_FOUND', title: 'Not found', status: 404, detail: 'missing', type: 'about:blank', traceId: 't1' }), { status: 404, headers: { 'Content-Type': 'application/problem+json' } }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ jobId: 'job-1', paperId: 102, targetMode: 'FULL_TEXT', schemaVersion: 1, promptVersion: 'lens-v1.0', status: 'PENDING', retryCount: 0, lastErrorCode: null }), { status: 202, headers: { 'Content-Type': 'application/json' } }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ jobId: 'job-1', paperId: 102, targetMode: 'FULL_TEXT', schemaVersion: 1, promptVersion: 'lens-v1.0', status: 'PARTIAL', retryCount: 0, lastErrorCode: null }), { status: 200, headers: { 'Content-Type': 'application/json' } }))
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            paperId: 102,
            sourceMode: 'FULL_TEXT_VERIFIED',
            schemaVersion: 1,
            promptVersion: 'lens-v1.0',
            modelName: 'gemini-helium',
            axes: {
              FRAMING: {
                status: 'VERIFIED',
                headline: '원문 기반 검증 성공',
                evidence: [{
                  sectionTitle: 'Method',
                  sentenceId: 'sec2_s01',
                  verbatimQuote: 'Our fine-tuning method improves transformer accuracy.',
                  matchScore: 0.96,
                  contextBefore: 'Baseline sentence before quote.',
                  contextAfter: 'Detail sentence after quote.',
                  oaSourceUrl: 'https://arxiv.org/pdf/2401.10000.pdf',
                }],
              },
              LIMITATIONS: { status: 'OMITTED_UNVERIFIED', evidence: [] },
            },
            omittedAxes: ['LIMITATIONS'],
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

    render(<PaperLensPanel paperId={102} />);
    await waitFor(() => expect(screen.getByRole('button', { name: '본문 근거 검증 분석 (비동기)' })).toBeTruthy());

    fireEvent.click(screen.getByRole('button', { name: '본문 근거 검증 분석 (비동기)' }));
    await waitFor(() => {
      expect(screen.getByText(/FULL_TEXT_VERIFIED/)).toBeTruthy();
      expect(screen.getByText(/작업 PARTIAL/)).toBeTruthy();
      expect(screen.getByText(/sec2_s01/)).toBeTruthy();
      expect(screen.getByText(/96%/)).toBeTruthy();
      expect(screen.getByText(/근거 미검증 제외 축: LIMITATIONS/)).toBeTruthy();
      expect(screen.getByText('OMITTED_UNVERIFIED')).toBeTruthy();
    });

    fireEvent.click(screen.getByRole('button', { name: /sec2_s01/ }));
    expect(screen.getByRole('dialog', { name: '원문 근거 상세 보기' })).toBeTruthy();
    expect(screen.getByText('Baseline sentence before quote.')).toBeTruthy();
    fireEvent.keyDown(window, { key: 'Escape' });
    expect(screen.queryByRole('dialog', { name: '원문 근거 상세 보기' })).toBeNull();
  });

  it('auto-closes EvidenceJumpDrawer when paperId changes', async () => {
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            paperId: 10,
            sourceMode: 'FULL_TEXT_VERIFIED',
            schemaVersion: 1,
            promptVersion: 'lens-v1.0',
            modelName: 'gemini-helium',
            axes: {
              FRAMING: {
                status: 'VERIFIED',
                headline: 'First',
                evidence: [{ sectionTitle: 'Method', sentenceId: 'sec2_s01', verbatimQuote: 'First quote.', matchScore: 0.95 }],
              },
            },
            omittedAxes: [],
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(new Response(null, { status: 204 }));

    const { rerender } = render(<PaperLensPanel paperId={10} />);
    await waitFor(() => expect(screen.getByRole('button', { name: /sec2_s01/ })).toBeTruthy());
    fireEvent.click(screen.getByRole('button', { name: /sec2_s01/ }));
    expect(screen.getByRole('dialog', { name: '원문 근거 상세 보기' })).toBeTruthy();

    rerender(<PaperLensPanel paperId={11} />);
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '원문 근거 상세 보기' })).toBeNull());
  });

  it('shows neutral prompt on initial 404 and displays lastErrorDetail on failed job', async () => {
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({ errorCode: 'PAPER_NOT_FOUND', title: 'Not found', status: 404, detail: 'missing', type: 'about:blank', traceId: 't1' }),
          { status: 404, headers: { 'Content-Type': 'application/problem+json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({ jobId: 'job-2', paperId: 4, targetMode: 'FULL_TEXT', schemaVersion: 1, promptVersion: 'lens-v1.0', status: 'PENDING', retryCount: 0, lastErrorCode: null, lastErrorDetail: null }),
          { status: 202, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            jobId: 'job-2',
            paperId: 4,
            targetMode: 'FULL_TEXT',
            schemaVersion: 1,
            promptVersion: 'lens-v1.0',
            status: 'FAILED',
            retryCount: 1,
            lastErrorCode: 'EXTERNAL_LLM_ERROR',
            lastErrorDetail: 'Gemini API 402 Payment Required (gemini-helium)',
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

    render(<PaperLensPanel paperId={4} />);
    await waitFor(() => {
      expect(screen.getByText(/아직 이 논문의 5축 저자 관점이 추출되지 않았습니다/)).toBeTruthy();
      expect(screen.getByRole('button', { name: '지금 초록 빠른 분석 실행' })).toBeTruthy();
    });
    expect(screen.queryByRole('alert')).toBeNull();

    fireEvent.click(screen.getByRole('button', { name: '본문 근거 검증 분석 (비동기)' }));
    await waitFor(() => {
      const alert = screen.getByRole('alert');
      expect(alert.textContent).toContain('402 Payment Required');
    });
  });

  it('handles 204 No Content silently and supports opt-in auto abstract analysis', async () => {
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            jobId: 'job-auto',
            paperId: 2,
            targetMode: 'ABSTRACT_FALLBACK',
            schemaVersion: 1,
            promptVersion: 'lens-v1.0',
            status: 'DONE',
            retryCount: 0,
            lastErrorCode: null,
            lastErrorDetail: null,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            paperId: 2,
            sourceMode: 'ABSTRACT_ONLY',
            schemaVersion: 1,
            promptVersion: 'lens-v1.0',
            modelName: 'gemini-helium',
            axes: { FRAMING: { status: 'VERIFIED', headline: '자동 초록 추출 완료', evidence: [] } },
            omittedAxes: [],
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

    const { rerender } = render(<PaperLensPanel paperId={1} />);
    await waitFor(() => {
      expect(screen.getByRole('button', { name: '지금 초록 빠른 분석 실행' })).toBeTruthy();
    });
    expect(String(fetchSpy.mock.calls[0]?.[0] ?? '')).toContain('allowEmpty=true');

    fireEvent.click(screen.getByLabelText('미분석 논문 자동 초록 분석'));
    rerender(<PaperLensPanel paperId={2} />);

    await waitFor(() => {
      expect(screen.getByText('자동 초록 추출 완료')).toBeTruthy();
    });
  });
});
