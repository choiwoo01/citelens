/**
 * @citelens-id: CL-SHR-MDL-002
 * @citelens-feature: shared
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 연구 노트 기록(필터 맥락·5축 관점·읽기 순서·메모·스크랩) 순수 타입 및 불변 병합기
 * @citelens-reqs: FR-101, FR-201, FR-301, FR-401
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-MDL-002.md
 * @citelens-depends-on: CL-LNS-MDL-001, CL-PPR-MDL-001, CL-TRE-MDL-001
 */
import type { DependencyTreeResponse, TreeNode } from '@/features/dependencytree/model/treeTypes';
import type { PaperLensResponse } from '@/features/lens/model/lensTypes';
import type {
  ActivePaperFilterSnapshot,
  PaperSummary,
  ReviewStatus,
  VenueTier,
} from '@/features/paper/model/paperTypes';

export interface ResearchFilterContext {
  readonly source: 'SEARCH' | 'PRESET' | 'TREE';
  readonly label: string;
  readonly summary: string;
}

export interface RecordedLensAxisSummary {
  readonly axis: string;
  readonly status: 'VERIFIED' | 'OMITTED_UNVERIFIED';
  readonly summary: string;
  readonly quotes: readonly string[];
}

export interface RecordedLensSnapshot {
  readonly sourceMode: PaperLensResponse['sourceMode'];
  readonly modelName: string;
  readonly promptVersion: string;
  readonly axes: readonly RecordedLensAxisSummary[];
}

export interface RecordedReadingStep {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number;
  readonly reviewStatus: ReviewStatus;
}

export interface RecordedPaperNote {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number;
  readonly venueTier: VenueTier;
  readonly venueRaw: string | null;
  readonly reviewStatus: ReviewStatus;
  readonly fwci: number | null;
  readonly citationCount: number;
  readonly hasCode: boolean;
  readonly primaryRepoUrl: string | null;
  readonly bookmarked: boolean;
  readonly memo: string;
  readonly filterContexts: readonly ResearchFilterContext[];
  readonly lens: RecordedLensSnapshot | null;
  readonly readingOrder: readonly RecordedReadingStep[];
  readonly viewedAt: string;
}

export function describeFilterSnapshot(ctx: ActivePaperFilterSnapshot): ResearchFilterContext {
  const parts = [
    ctx.domainProfile || null,
    ctx.query ? `"${ctx.query}"` : null,
    ctx.venueTiers.length > 0 ? ctx.venueTiers.join('/') : null,
    ctx.yearFrom !== null || ctx.yearTo !== null ? `${ctx.yearFrom ?? '*'}~${ctx.yearTo ?? '*'}` : null,
    ctx.minCitations !== null && ctx.minCitations > 0 ? `인용≥${ctx.minCitations}` : null,
    ctx.peerReviewedOnly ? '동료심사 전용' : null,
    ctx.hasCodeOnly ? '코드 공개' : null,
  ].filter((p): p is string => p !== null);
  return { source: ctx.source, label: ctx.label, summary: parts.join(' · ') || '기본 필터' };
}

function mergeContext(
  existing: readonly ResearchFilterContext[],
  incoming: ResearchFilterContext
): readonly ResearchFilterContext[] {
  const key = `${incoming.source}:${incoming.label}`;
  return existing.some((item) => `${item.source}:${item.label}` === key)
    ? existing
    : [incoming, ...existing].slice(0, 5);
}

export function upsertViewedPaper(
  notes: readonly RecordedPaperNote[],
  paper: PaperSummary,
  context: ResearchFilterContext,
  nowIso: string
): readonly RecordedPaperNote[] {
  const found = notes.find((n) => n.paperId === paper.paperId);
  const next: RecordedPaperNote = {
    paperId: paper.paperId,
    title: paper.title,
    publishedYear: paper.publishedYear,
    venueTier: paper.venueTier,
    venueRaw: paper.venueRaw,
    reviewStatus: paper.reviewStatus,
    fwci: paper.fwci,
    citationCount: paper.citationCount,
    hasCode: paper.hasCode,
    primaryRepoUrl: paper.primaryRepoUrl,
    bookmarked: found?.bookmarked ?? false,
    memo: found?.memo ?? '',
    filterContexts: found ? mergeContext(found.filterContexts, context) : [context],
    lens: found?.lens ?? null,
    readingOrder: found?.readingOrder ?? [],
    viewedAt: nowIso,
  };
  return [next, ...notes.filter((n) => n.paperId !== paper.paperId)];
}

export function upsertTreeNodeNote(
  notes: readonly RecordedPaperNote[],
  node: TreeNode,
  context: ResearchFilterContext,
  nowIso: string
): readonly RecordedPaperNote[] {
  const found = notes.find((n) => n.paperId === node.paperId);
  const next: RecordedPaperNote = found
    ? { ...found, filterContexts: mergeContext(found.filterContexts, context), viewedAt: nowIso }
    : {
        paperId: node.paperId,
        title: node.title,
        publishedYear: node.publishedYear,
        venueTier: node.venueTier,
        venueRaw: null,
        reviewStatus: node.reviewStatus,
        fwci: node.fwci,
        citationCount: node.influentialCitations,
        hasCode: node.hasCode,
        primaryRepoUrl: null,
        bookmarked: false,
        memo: '',
        filterContexts: [context],
        lens: null,
        readingOrder: [],
        viewedAt: nowIso,
      };
  return [next, ...notes.filter((n) => n.paperId !== node.paperId)];
}

export function attachLensToNotes(
  notes: readonly RecordedPaperNote[],
  lens: PaperLensResponse
): readonly RecordedPaperNote[] {
  const idx = notes.findIndex((n) => n.paperId === lens.paperId);
  if (idx < 0) {
    return notes;
  }
  const axes: RecordedLensAxisSummary[] = Object.entries(lens.axes).map(([axis, entry]) => ({
    axis,
    status: entry.status,
    summary:
      entry.headline ??
      entry.differentiation ??
      entry.gain ??
      entry.boundary ??
      entry.detail ??
      (entry.status === 'OMITTED_UNVERIFIED' ? '원문 근거 미달 제외' : ''),
    quotes: entry.evidence.slice(0, 2).map((ev) => `[${ev.sentenceId}] "${ev.verbatimQuote}"`),
  }));
  const snapshot: RecordedLensSnapshot = {
    sourceMode: lens.sourceMode,
    modelName: lens.modelName,
    promptVersion: lens.promptVersion,
    axes,
  };
  if (JSON.stringify(notes[idx]?.lens) === JSON.stringify(snapshot)) {
    return notes;
  }
  return notes.map((n, i) => (i === idx ? { ...n, lens: snapshot } : n));
}

export function attachTreeToNotes(
  notes: readonly RecordedPaperNote[],
  tree: DependencyTreeResponse
): readonly RecordedPaperNote[] {
  const idx = notes.findIndex((n) => n.paperId === tree.seedPaperId);
  if (idx < 0) {
    return notes;
  }
  const steps: RecordedReadingStep[] = [...tree.nodes]
    .sort((a, b) => a.readingOrderRank - b.readingOrderRank)
    .map((node) => ({
      paperId: node.paperId,
      title: node.title,
      publishedYear: node.publishedYear,
      reviewStatus: node.reviewStatus,
    }));
  if (JSON.stringify(notes[idx]?.readingOrder) === JSON.stringify(steps)) {
    return notes;
  }
  return notes.map((n, i) => (i === idx ? { ...n, readingOrder: steps } : n));
}
