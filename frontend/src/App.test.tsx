import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from '@/App';

vi.mock('@xyflow/react', () => ({
  MarkerType: { ArrowClosed: 'arrowclosed' },
  ReactFlow: () => <div data-testid="mock-react-flow" />,
  Background: () => null,
  Controls: () => null,
}));

describe('App', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    window.localStorage?.clear?.();
    window.history.replaceState(null, '', '/');
  });

  it('renders loading state and then resolved Gemini metadata', async () => {
    let resolveFetch!: (value: Response) => void;
    vi.spyOn(globalThis, 'fetch').mockReturnValueOnce(
      new Promise<Response>((resolve) => {
        resolveFetch = resolve;
      })
    );

    render(<App />);
    expect(screen.getByText('시스템 메타 정보를 조회 중입니다...')).toBeTruthy();

    resolveFetch(
      new Response(
        JSON.stringify({
          service: 'citelens-api',
          llmProvider: 'gemini',
          filterModel: 'gemini-3.5-flash-lite',
          lensModel: 'gemini-helium',
          lensSchemaVersion: 1,
          lensPromptVersion: 'lens-v1.0',
          filterPromptVersion: 'filter-assist-v1.0',
          timestamp: '2026-12-23T09:00:00Z',
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    await waitFor(() => {
      expect(screen.getByText('citelens-api')).toBeTruthy();
      expect(screen.getByText(/gemini-3\.5-flash-lite/)).toBeTruthy();
      expect(screen.getByText(/gemini-helium/)).toBeTruthy();
    });
  });

  it('renders accessible error state when backend call fails', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          type: 'https://citelens.dev/errors/internal_error',
          title: 'Internal server error',
          status: 500,
          detail: 'Unexpected server error',
          errorCode: 'INTERNAL_ERROR',
          traceId: 'trace-1',
        }),
        { status: 500, headers: { 'Content-Type': 'application/problem+json' } }
      )
    );

    render(<App />);
    await waitFor(() => {
      const alert = screen.getByRole('alert');
      expect(alert.textContent).toContain('Unexpected server error');
    });
  });

  it('attaches loaded 5-axis lens to notebook without triggering infinite update loop', async () => {
    const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
    vi.spyOn(globalThis, 'fetch').mockImplementation((input) => {
      const url = String(input);
      if (url.includes('/api/v1/system/meta')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              service: 'citelens-api',
              llmProvider: 'gemini',
              filterModel: 'gemini-3.5-flash-lite',
              lensModel: 'gemini-helium',
              lensSchemaVersion: 1,
              lensPromptVersion: 'lens-v1.0',
              filterPromptVersion: 'filter-assist-v1.0',
              timestamp: '2026-12-23T09:00:00Z',
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      if (url.includes('/api/v1/papers?')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              items: [
                {
                  paperId: 4,
                  title: 'Chain-Of-Thought Prompting',
                  publishedYear: 2022,
                  venueRaw: 'NeurIPS',
                  venueTier: 'TOP_CONF',
                  domainProfile: 'CS_AI',
                  documentType: 'CONFERENCE_MAIN',
                  reviewStatus: 'VERIFIED_HIGH',
                  fwci: 10.2,
                  citedByPercentile: 99,
                  topics: ['LLM'],
                  retractionReason: null,
                  categories: ['cs.CL'],
                  hasCode: false,
                  primaryRepoUrl: null,
                  isOpenAccess: true,
                  citationCount: 40000,
                  influentialCitations: 8000,
                  citationAcceleration: 35.0,
                },
              ],
              nextCursor: null,
              hasNext: false,
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      if (url.includes('/api/v1/papers/4/authors')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({ paperId: 4, authors: [] }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      if (url.includes('/api/v1/papers/4/lens')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              paperId: 4,
              sourceMode: 'ABSTRACT_ONLY',
              schemaVersion: 1,
              promptVersion: 'lens-v1.0',
              modelName: 'gemini-helium',
              axes: { FRAMING: { status: 'VERIFIED', headline: '중간 추론 단계 제시', evidence: [] } },
              omittedAxes: [],
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      if (url.includes('/api/v1/papers/4/dependency-tree')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              seedPaperId: 4,
              meta: {
                requestedHops: 3,
                maxNodes: 30,
                totalNodes: 1,
                cycleRemovedCount: 0,
                retractedAncestorCount: 0,
                concernAncestorCount: 0,
                preprintAncestorCount: 0,
                partialGraph: false,
                cacheHit: false,
                direction: 'BACKWARD',
                truncationReasons: ['COMPLETE'],
                mainPathPaperIds: [4],
              },
              nodes: [
                {
                  paperId: 4,
                  title: 'Chain-Of-Thought Prompting',
                  publishedYear: 2022,
                  venueTier: 'TOP_CONF',
                  reviewStatus: 'VERIFIED_HIGH',
                  documentType: 'CONFERENCE_MAIN',
                  fwci: 10.2,
                  depth: 0,
                  readingOrderRank: 1,
                  hasCode: false,
                  influentialCitations: 8000,
                },
              ],
              edges: [],
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      if (url.includes('/api/v1/papers/4/related-works')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              seedPaperId: 4,
              cacheHit: false,
              timedOutFallback: false,
              priorWorks: [],
              derivativeWorks: [],
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      if (url.includes('/api/v1/papers/4/retraction-impact')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              seedPaperId: 4,
              seedTitle: 'Chain-Of-Thought Prompting',
              seedReviewStatus: 'VERIFIED_HIGH',
              retractionReason: null,
              retractionNoticeDoi: null,
              maxHops: 3,
              totalImpactedPapers: 0,
              criticalMethodOrResultCount: 0,
              truncated: false,
              countsByHop: {},
              impactedPapers: [],
            }),
            { status: 200, headers: { 'Content-Type': 'application/json' } }
          )
        );
      }
      return Promise.resolve(new Response(null, { status: 404 }));
    });

    render(<App />);
    await waitFor(() => expect(screen.getByText('citelens-api')).toBeTruthy());
    fireEvent.click(screen.getByRole('button', { name: '검색' }));
    await waitFor(() => expect(screen.getByRole('button', { name: 'Chain-Of-Thought Prompting' })).toBeTruthy());
    fireEvent.click(screen.getByRole('button', { name: 'Chain-Of-Thought Prompting' }));

    await waitFor(() => {
      expect(screen.getByText('중간 추론 단계 제시')).toBeTruthy();
      expect(screen.getByText(/5축 관점 저장됨/)).toBeTruthy();
    });
    const maxDepthCalls = errorSpy.mock.calls.filter((args) =>
      args.some((arg) => String(arg).includes('Maximum update depth exceeded'))
    );
    expect(maxDepthCalls).toHaveLength(0);
    expect(screen.queryByRole('alert')).toBeNull();
    fireEvent.click(screen.getByRole('button', { name: 'Chain-Of-Thought Prompting 비교에 추가' }));
    await waitFor(() => {
      expect(screen.getByText('1 / 5편 선택')).toBeTruthy();
    });
    const s2Link = screen.getByRole('link', { name: 'Semantic Scholar' }) as HTMLAnchorElement;
    expect(s2Link.getAttribute('href')).toBe('https://www.semanticscholar.org/?utm_source=api');
    expect(window.location.search).toBe('?paperId=4');
  });
});
