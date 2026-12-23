/**
 * @citelens-id: CL-PPR-HOK-001
 * @citelens-feature: paper
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 분야 프로파일·동료심사 기본 ON 필터 및 Keyset 추가 로드 상태 관리 훅
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-HOK-001.md
 * @citelens-depends-on: CL-PPR-API-001, CL-PPR-MDL-001
 */
import { useCallback, useState } from 'react';
import { searchPapers } from '@/features/paper/api/paperApi';
import type {
  DocumentType,
  DomainProfile,
  PaperSearchMode,
  PaperSortBy,
  PaperSummary,
  VenueTier,
} from '@/features/paper/model/paperTypes';

export interface PaperSearchState {
  readonly items: readonly PaperSummary[];
  readonly nextCursor: string | null;
  readonly hasNext: boolean;
  readonly loading: boolean;
  readonly errorMessage: string | null;
  readonly query: string;
  readonly domainProfile: DomainProfile | '';
  readonly peerReviewedOnly: boolean;
  readonly excludeRetracted: boolean;
  readonly documentType: DocumentType | '';
  readonly venueTier: VenueTier | '';
  readonly hasCodeOnly: boolean;
  readonly hybrid: boolean;
  readonly searchMode: PaperSearchMode | null;
  readonly sortBy: PaperSortBy;
  readonly setQuery: (q: string) => void;
  readonly setDomainProfile: (profile: DomainProfile | '') => void;
  readonly setPeerReviewedOnly: (value: boolean) => void;
  readonly setExcludeRetracted: (value: boolean) => void;
  readonly setDocumentType: (docType: DocumentType | '') => void;
  readonly setVenueTier: (tier: VenueTier | '') => void;
  readonly setHasCodeOnly: (value: boolean) => void;
  readonly setHybrid: (value: boolean) => void;
  readonly setSortBy: (sort: PaperSortBy) => void;
  readonly runSearch: () => Promise<void>;
  readonly loadMore: () => Promise<void>;
}

export function usePaperSearch(): PaperSearchState {
  const [query, setQuery] = useState('');
  const [domainProfile, setDomainProfile] = useState<DomainProfile | ''>('CS_AI');
  const [peerReviewedOnly, setPeerReviewedOnly] = useState(true);
  const [excludeRetracted, setExcludeRetracted] = useState(true);
  const [documentType, setDocumentType] = useState<DocumentType | ''>('');
  const [venueTier, setVenueTier] = useState<VenueTier | ''>('');
  const [hasCodeOnly, setHasCodeOnly] = useState(false);
  const [hybrid, setHybrid] = useState(false);
  const [searchMode, setSearchMode] = useState<PaperSearchMode | null>(null);
  const [sortBy, setSortBy] = useState<PaperSortBy>('FWCI');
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
          domainProfile,
          peerReviewedOnly,
          excludeRetracted,
          documentTypes: documentType ? [documentType] : undefined,
          venueTiers: venueTier ? [venueTier] : undefined,
          hasCode: hasCodeOnly ? true : undefined,
          hybrid,
          sortBy,
          cursor,
          limit: 20,
        });
        setItems((prev) => (append ? [...prev, ...res.items] : res.items));
        setNextCursor(res.nextCursor);
        setHasNext(res.hasNext);
        setSearchMode(res.searchMode ?? 'LEXICAL');
      } catch (err: unknown) {
        setErrorMessage(err instanceof Error ? err.message : '검색 요청에 실패했습니다.');
      } finally {
        setLoading(false);
      }
    },
    [query, domainProfile, peerReviewedOnly, excludeRetracted, documentType, venueTier, hasCodeOnly, hybrid, sortBy]
  );

  const runSearch = useCallback(() => execute(null, false), [execute]);
  const loadMore = useCallback(() => {
    if (!nextCursor) {
      return Promise.resolve();
    }
    return execute(nextCursor, true);
  }, [execute, nextCursor]);

  return {
    items, nextCursor, hasNext, loading, errorMessage,
    query, domainProfile, peerReviewedOnly, excludeRetracted, documentType, venueTier, hasCodeOnly,
    hybrid, searchMode, sortBy,
    setQuery, setDomainProfile, setPeerReviewedOnly, setExcludeRetracted, setDocumentType,
    setVenueTier, setHasCodeOnly, setHybrid, setSortBy, runSearch, loadMore,
  };
}
