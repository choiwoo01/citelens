/**
 * @citelens-id: CL-PPR-HOK-001
 * @citelens-feature: paper
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 고급 필터 검색 및 Keyset 추가 로드 상태 관리 React 훅
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-HOK-001.md
 * @citelens-depends-on: CL-PPR-API-001, CL-PPR-MDL-001
 */
import { useCallback, useState } from 'react';
import { searchPapers } from '@/features/paper/api/paperApi';
import type { PaperSortBy, PaperSummary, VenueTier } from '@/features/paper/model/paperTypes';

export interface PaperSearchState {
  readonly items: readonly PaperSummary[];
  readonly nextCursor: string | null;
  readonly hasNext: boolean;
  readonly loading: boolean;
  readonly errorMessage: string | null;
  readonly query: string;
  readonly venueTier: VenueTier | '';
  readonly hasCodeOnly: boolean;
  readonly sortBy: PaperSortBy;
  readonly setQuery: (q: string) => void;
  readonly setVenueTier: (tier: VenueTier | '') => void;
  readonly setHasCodeOnly: (value: boolean) => void;
  readonly setSortBy: (sort: PaperSortBy) => void;
  readonly runSearch: () => Promise<void>;
  readonly loadMore: () => Promise<void>;
}

export function usePaperSearch(): PaperSearchState {
  const [query, setQuery] = useState('');
  const [venueTier, setVenueTier] = useState<VenueTier | ''>('');
  const [hasCodeOnly, setHasCodeOnly] = useState(false);
  const [sortBy, setSortBy] = useState<PaperSortBy>('CITATION_ACCELERATION');
  const [items, setItems] = useState<readonly PaperSummary[]>([]);
  const [nextCursor, setNextCursor] = useState<string | null>(null);
  const [hasNext, setHasNext] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const execute = useCallback(
    async (cursor: string | null, append: boolean) => {
      setLoading(true);
      setErrorMessage(null);
      try {
        const res = await searchPapers({
          query,
          venueTiers: venueTier ? [venueTier] : undefined,
          hasCode: hasCodeOnly ? true : undefined,
          sortBy,
          cursor,
          limit: 20,
        });
        setItems((prev) => (append ? [...prev, ...res.items] : res.items));
        setNextCursor(res.nextCursor);
        setHasNext(res.hasNext);
      } catch (err: unknown) {
        setErrorMessage(err instanceof Error ? err.message : '검색 요청에 실패했습니다.');
      } finally {
        setLoading(false);
      }
    },
    [query, venueTier, hasCodeOnly, sortBy]
  );

  const runSearch = useCallback(() => execute(null, false), [execute]);
  const loadMore = useCallback(() => {
    if (!nextCursor) {
      return Promise.resolve();
    }
    return execute(nextCursor, true);
  }, [execute, nextCursor]);

  return {
    items,
    nextCursor,
    hasNext,
    loading,
    errorMessage,
    query,
    venueTier,
    hasCodeOnly,
    sortBy,
    setQuery,
    setVenueTier,
    setHasCodeOnly,
    setSortBy,
    runSearch,
    loadMore,
  };
}
