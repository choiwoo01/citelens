import { act, renderHook } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { useTreeNavigationHistory } from '@/features/dependencytree/hooks/useTreeNavigationHistory';

describe('useTreeNavigationHistory', () => {
  it('supports visit, back, forward, branch truncation, title update, and reset', () => {
    const { result } = renderHook(() => useTreeNavigationHistory());

    act(() => result.current.visit(1, 'Paper A'));
    act(() => result.current.visit(2, 'Paper B'));
    act(() => result.current.visit(3, 'Paper C'));
    expect(result.current.entries).toHaveLength(3);
    expect(result.current.currentIndex).toBe(2);
    expect(result.current.canGoBack).toBe(true);
    expect(result.current.canGoForward).toBe(false);

    act(() => result.current.goBack());
    expect(result.current.currentIndex).toBe(1);
    expect(result.current.canGoForward).toBe(true);

    act(() => result.current.visit(4, 'Paper D'));
    expect(result.current.entries.map((e) => e.paperId)).toEqual([1, 2, 4]);
    expect(result.current.canGoForward).toBe(false);

    act(() => result.current.updateTitle(4, 'Paper D Updated'));
    expect(result.current.entries[2]?.title).toBe('Paper D Updated');

    act(() => result.current.resetToRoot());
    expect(result.current.currentIndex).toBe(0);
    expect(result.current.entries[0]?.paperId).toBe(1);
  });
});
