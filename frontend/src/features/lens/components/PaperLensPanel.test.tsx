import { cleanup, render, screen, waitFor } from '@testing-library/react';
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
});
