/**
 * @citelens-id: CL-PPR-HOK-001
 * @citelens-feature: paper
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 분야 프로파일·동료심사 기본 ON·프리셋 일괄 적용 및 Keyset 추가 로드 훅
 * @citelens-reqs: FR-101, FR-201
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-HOK-001.md
 * @citelens-depends-on: CL-PPR-API-001, CL-PPR-MDL-001
 */
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { searchPapers } from '@/features/paper/api/paperApi';
import type {
  ActivePaperFilterSnapshot,
  AppliedFilterPreset,
  DocumentType,
  DomainProfile,
  PaperSearchMode,
  PaperSortBy,
  PaperSummary,
  VenueTier,
} from '@/features/paper/model/paperTypes';

interface FilterDraft {
  readonly query: string;
  readonly domainProfile: DomainProfile | '';
  readonly peerReviewedOnly: boolean;
  readonly excludeRetracted: boolean;
  readonly documentType: DocumentType | '';
  readonly venueTiers: readonly VenueTier[];
  readonly yearFrom: string;
  readonly yearTo: string;
  readonly minCitations: string;
  readonly categories: readonly string[];
  readonly hasCodeOnly: boolean;
  readonly hybrid: boolean;
  readonly sortBy: PaperSortBy;
}

const DEFAULT_DRAFT: FilterDraft = {
  query: '',
  domainProfile: 'CS_AI',
  peerReviewedOnly: true,
  excludeRetracted: true,
  documentType: '',
  venueTiers: [],
  yearFrom: '',
  yearTo: '',
  minCitations: '',
  categories: [],
  hasCodeOnly: false,
  hybrid: false,
  sortBy: 'FWCI',
};

function parseOptionalInt(raw: string): number | null {
  const trimmed = raw.trim();
  if (trimmed.length === 0) {
    return null;
  }
  const n = Number(trimmed);
  return Number.isInteger(n) ? n : null;
}

export function usePaperSearch(appliedPreset?: AppliedFilterPreset | null) {
  const [draft, setDraft] = useState<FilterDraft>(DEFAULT_DRAFT);
  const [activePresetLabel, setActivePresetLabel] = useState<string | null>(null);
  const [items, setItems] = useState<readonly PaperSummary[]>([]);
  const [nextCursor, setNextCursor] = useState<string | null>(null);
  const [hasNext, setHasNext] = useState(false);
  const [searchMode, setSearchMode] = useState<PaperSearchMode | null>(null);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const lastSeqRef = useRef<number | null>(null);

  const runWithDraft = useCallback(async (target: FilterDraft, cursor: string | null, append: boolean) => {
    setLoading(true);
    setErrorMessage(null);
    try {
      const res = await searchPapers({
        query: target.query,
        domainProfile: target.domainProfile,
        peerReviewedOnly: target.peerReviewedOnly,
        excludeRetracted: target.excludeRetracted,
        documentTypes: target.documentType ? [target.documentType] : undefined,
        venueTiers: target.venueTiers.length > 0 ? target.venueTiers : undefined,
        categories: target.categories.length > 0 ? target.categories : undefined,
        yearFrom: parseOptionalInt(target.yearFrom),
        yearTo: parseOptionalInt(target.yearTo),
        minCitations: parseOptionalInt(target.minCitations),
        hasCode: target.hasCodeOnly ? true : undefined,
        hybrid: target.hybrid,
        sortBy: target.sortBy,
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
  }, []);

  useEffect(() => {
    if (!appliedPreset || appliedPreset.applySeq === lastSeqRef.current) {
      return;
    }
    lastSeqRef.current = appliedPreset.applySeq;
    const next: FilterDraft = {
      query: appliedPreset.query,
      domainProfile: appliedPreset.domainProfile,
      peerReviewedOnly: appliedPreset.peerReviewedOnly,
      excludeRetracted: true,
      documentType: '',
      venueTiers: appliedPreset.venueTiers,
      yearFrom: appliedPreset.yearFrom !== null ? String(appliedPreset.yearFrom) : '',
      yearTo: appliedPreset.yearTo !== null ? String(appliedPreset.yearTo) : '',
      minCitations: appliedPreset.minCitations !== null && appliedPreset.minCitations > 0
        ? String(appliedPreset.minCitations)
        : '',
      categories: appliedPreset.categories,
      hasCodeOnly: appliedPreset.hasCodeOnly,
      hybrid: false,
      sortBy: appliedPreset.sortBy,
    };
    setDraft(next);
    setActivePresetLabel(appliedPreset.presetLabel);
    void runWithDraft(next, null, false);
  }, [appliedPreset, runWithDraft]);

  const updateField = useCallback(<K extends keyof FilterDraft>(key: K, value: FilterDraft[K]) => {
    setDraft((prev) => ({ ...prev, [key]: value }));
  }, []);

  const clearPresetFilters = useCallback(() => {
    setDraft((prev) => ({
      ...prev,
      venueTiers: [],
      yearFrom: '',
      yearTo: '',
      minCitations: '',
      categories: [],
    }));
    setActivePresetLabel(null);
  }, []);

  const runSearch = useCallback(() => runWithDraft(draft, null, false), [draft, runWithDraft]);
  const loadMore = useCallback(() => {
    if (!nextCursor) {
      return Promise.resolve();
    }
    return runWithDraft(draft, nextCursor, true);
  }, [draft, nextCursor, runWithDraft]);

  const filterSnapshot: ActivePaperFilterSnapshot = useMemo(() => ({
    source: activePresetLabel ? 'PRESET' : 'SEARCH',
    label: activePresetLabel ?? (draft.query.trim() ? `검색: ${draft.query.trim()}` : `검색: ${draft.domainProfile || '전 분야'}`),
    query: draft.query.trim(),
    domainProfile: draft.domainProfile,
    peerReviewedOnly: draft.peerReviewedOnly,
    venueTiers: draft.venueTiers,
    yearFrom: parseOptionalInt(draft.yearFrom),
    yearTo: parseOptionalInt(draft.yearTo),
    minCitations: parseOptionalInt(draft.minCitations),
    hasCodeOnly: draft.hasCodeOnly,
    sortBy: draft.sortBy,
    hybrid: draft.hybrid,
  }), [activePresetLabel, draft]);

  return {
    ...draft,
    activePresetLabel,
    items,
    nextCursor,
    hasNext,
    searchMode,
    loading,
    errorMessage,
    filterSnapshot,
    setQuery: (v: string) => updateField('query', v),
    setDomainProfile: (v: DomainProfile | '') => updateField('domainProfile', v),
    setPeerReviewedOnly: (v: boolean) => updateField('peerReviewedOnly', v),
    setExcludeRetracted: (v: boolean) => updateField('excludeRetracted', v),
    setDocumentType: (v: DocumentType | '') => updateField('documentType', v),
    setVenueTier: (v: VenueTier | '') => updateField('venueTiers', v ? [v] : []),
    setYearFrom: (v: string) => updateField('yearFrom', v),
    setYearTo: (v: string) => updateField('yearTo', v),
    setMinCitations: (v: string) => updateField('minCitations', v),
    setHasCodeOnly: (v: boolean) => updateField('hasCodeOnly', v),
    setHybrid: (v: boolean) => updateField('hybrid', v),
    setSortBy: (v: PaperSortBy) => updateField('sortBy', v),
    clearPresetFilters,
    runSearch,
    loadMore,
  };
}
