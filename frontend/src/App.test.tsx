import { cleanup, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from '@/App';

describe('App', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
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
});
