import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { FilterAssistPanel } from '@/features/filterassist/components/FilterAssistPanel';

describe('FilterAssistPanel', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('does not auto-fetch on mount and renders 3 presets, degraded banner, and relaxation badge', async () => {
    const onSelect = vi.fn();
    const onApplyPreset = vi.fn();
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          degradedMode: true,
          promptVersion: 'filter-assist-v1.0',
          presets: [
            {
              presetType: 'FOUNDATIONAL_LINEAGE',
              rationale: '기초 계보 설명',
              criteria: {
                presetType: 'FOUNDATIONAL_LINEAGE',
                keywords: ['retrieval'],
                categories: ['cs.IR'],
                yearFrom: null,
                yearTo: null,
                venueTiers: ['TOP_CONF', 'TOP_JOURNAL'],
                hasCode: null,
                minCitations: 20,
                sortBy: 'CITATION_COUNT',
              },
              estimatedCount: 42,
              excludedPreprintCount: 12,
              excludedRetractedCount: 3,
              countMode: 'EXACT',
              cacheHit: false,
              fallbackBroadened: true,
              yearlyDistribution: [{ year: 2023, count: 20 }, { year: 2024, count: 22 }],
              samplePapers: [
                {
                  paperId: 77,
                  title: 'Dense Passage Retrieval',
                  publishedYear: 2020,
                  venueRaw: 'EMNLP',
                  venueTier: 'TOP_CONF',
                  domainProfile: 'CS_AI',
                  documentType: 'CONFERENCE_MAIN',
                  reviewStatus: 'VERIFIED_HIGH',
                  fwci: 5.2,
                  citedByPercentile: 95,
                  topics: ['IR'],
                  retractionReason: null,
                  categories: ['cs.IR'],
                  hasCode: true,
                  primaryRepoUrl: null,
                  isOpenAccess: true,
                  citationCount: 5000,
                  influentialCitations: 1200,
                  citationAcceleration: 18.0,
                },
              ],
              relaxationHistory: [
                { step: 1, field: 'hasCode', before: 'true', after: 'null', reason: '결과 부족' },
              ],
            },
            {
              presetType: 'RECENT_MOMENTUM',
              rationale: '최신 연구 설명',
              criteria: {
                presetType: 'RECENT_MOMENTUM',
                keywords: ['retrieval'],
                categories: ['cs.CL'],
                yearFrom: 2023,
                yearTo: null,
                venueTiers: ['TOP_CONF', 'TOP_JOURNAL', 'OTHER_VENUE'],
                hasCode: null,
                minCitations: 0,
                sortBy: 'CITATION_ACCELERATION',
              },
              estimatedCount: 1000,
              excludedPreprintCount: 50,
              excludedRetractedCount: 1,
              countMode: 'CAPPED',
              cacheHit: true,
              fallbackBroadened: false,
              yearlyDistribution: [],
              samplePapers: [],
              relaxationHistory: [],
            },
            {
              presetType: 'PRACTICAL_IMPLEMENTATION',
              rationale: '실전 코드 설명',
              criteria: {
                presetType: 'PRACTICAL_IMPLEMENTATION',
                keywords: ['retrieval'],
                categories: ['cs.IR'],
                yearFrom: null,
                yearTo: null,
                venueTiers: ['TOP_CONF', 'TOP_JOURNAL', 'OTHER_VENUE'],
                hasCode: true,
                minCitations: 0,
                sortBy: 'INFLUENTIAL_CITATIONS',
              },
              estimatedCount: 15,
              excludedPreprintCount: 4,
              excludedRetractedCount: 0,
              countMode: 'EXACT',
              cacheHit: false,
              fallbackBroadened: false,
              yearlyDistribution: [],
              samplePapers: [],
              relaxationHistory: [],
            },
          ],
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(<FilterAssistPanel onSelectPaper={onSelect} onApplyPreset={onApplyPreset} />);
    expect(fetchSpy).toHaveBeenCalledTimes(0);

    fireEvent.change(screen.getByLabelText('연구 질문 입력'), { target: { value: 'RAG 검색 정확도' } });
    fireEvent.click(screen.getByRole('button', { name: '프리셋 3종 추천 + Dry-Run' }));

    await waitFor(() => {
      expect(screen.getByText(/규칙 기반 폴백 모드/)).toBeTruthy();
      expect(screen.getByText(/기초 계보 \(고인용 선행 연구\)/)).toBeTruthy();
      expect(screen.getByText(/최신 급상승 \(가속도 중심\)/)).toBeTruthy();
      expect(screen.getByText(/실전 구현 \(코드 공개 중심\)/)).toBeTruthy();
      expect(screen.getByText('프리프린트 제외 12')).toBeTruthy();
      expect(screen.getByText('철회 제외 3')).toBeTruthy();
      expect(screen.getByText(/자동 완화 1회 \(범위 확장\)/)).toBeTruthy();
    });

    const applyButtons = screen.getAllByRole('button', { name: '이 조건을 검색에 적용' });
    expect(applyButtons).toHaveLength(3);
    fireEvent.click(applyButtons[0]!);
    expect(onApplyPreset).toHaveBeenCalledWith(
      expect.objectContaining({
        presetType: 'FOUNDATIONAL_LINEAGE',
        query: 'retrieval',
        venueTiers: ['TOP_CONF', 'TOP_JOURNAL'],
        minCitations: 20,
        categories: ['cs.IR'],
        peerReviewedOnly: true,
        sortBy: 'CITATION_COUNT',
      })
    );

    fireEvent.click(screen.getByRole('button', { name: /Dense Passage Retrieval/ }));
    expect(onSelect).toHaveBeenCalledWith(77);
  });
});
