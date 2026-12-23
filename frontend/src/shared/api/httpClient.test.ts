import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, fetchSystemMeta } from '@/shared/api/httpClient';

describe('httpClient', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('parses system meta payload on 200 OK', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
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

    const meta = await fetchSystemMeta();
    expect(meta.llmProvider).toBe('gemini');
    expect(meta.lensModel).toBe('gemini-helium');
  });

  it('throws typed ApiError with RFC 7807 ProblemDetail on error response', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          type: 'https://citelens.dev/errors/paper_not_found',
          title: 'Paper not found',
          status: 404,
          detail: 'Paper 99 does not exist',
          errorCode: 'PAPER_NOT_FOUND',
          traceId: 'abc123',
        }),
        { status: 404, headers: { 'Content-Type': 'application/problem+json' } }
      )
    );

    await expect(fetchSystemMeta()).rejects.toMatchObject({
      name: 'ApiError',
      problem: { errorCode: 'PAPER_NOT_FOUND', status: 404, traceId: 'abc123' },
    });
    expect(ApiError).toBeDefined();
  });
});
