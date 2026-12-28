import { act, renderHook } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { useUrlDeepLink } from '@/shared/hooks/useUrlDeepLink';

describe('useUrlDeepLink', () => {
  afterEach(() => {
    window.history.replaceState(null, '', '/');
  });

  it('parses valid positive integer paperId and syncs while preserving history state and params', () => {
    window.history.replaceState({ tab: 'research' }, '', '/?foo=bar&paperId=4');
    const { result } = renderHook(() => useUrlDeepLink());
    expect(result.current.selectedPaperId).toBe(4);

    act(() => result.current.setSelectedPaperId(12));
    expect(window.location.search).toBe('?foo=bar&paperId=12');
    expect(window.history.state).toEqual({ tab: 'research' });

    act(() => result.current.setSelectedPaperId(null));
    expect(window.location.search).toBe('?foo=bar');
  });

  it('rejects invalid paperId values', () => {
    for (const invalid of ['0', '-5', 'abc', '12abc', '99999999999999999999']) {
      window.history.replaceState(null, '', `/?paperId=${invalid}`);
      const { result } = renderHook(() => useUrlDeepLink());
      expect(result.current.selectedPaperId).toBeNull();
    }
  });
});
