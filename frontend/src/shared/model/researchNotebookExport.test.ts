import { describe, expect, it } from 'vitest';
import type { PaperSummary } from '@/features/paper/model/paperTypes';
import { attachLensToNotes, describeFilterSnapshot, upsertViewedPaper } from '@/shared/model/researchNotebook';
import {
  formatNotesAsBibtex,
  formatNotesAsCsv,
  formatNotesAsJson,
  formatNotesAsMarkdown,
} from '@/shared/model/researchNotebookExport';

const SAMPLE_PAPER: PaperSummary = {
  paperId: 42,
  title: 'Retrieval-Augmented Generation, "NLP" {Survey}',
  publishedYear: 2024,
  venueRaw: 'NeurIPS 2024',
  venueTier: 'TOP_CONF',
  domainProfile: 'CS_AI',
  documentType: 'CONFERENCE_MAIN',
  reviewStatus: 'VERIFIED_HIGH',
  fwci: 8.5,
  citedByPercentile: 98,
  topics: ['RAG'],
  retractionReason: null,
  categories: ['cs.CL'],
  hasCode: true,
  primaryRepoUrl: 'https://github.com/example/rag',
  isOpenAccess: true,
  citationCount: 320,
  influentialCitations: 90,
  citationAcceleration: 15.2,
};

describe('researchNotebook & exporters', () => {
  it('upserts paper with filter context, merges lens snapshot, and preserves memo/bookmark', () => {
    const ctx = describeFilterSnapshot({
      source: 'PRESET',
      label: '기초 계보',
      query: 'rag',
      domainProfile: 'CS_AI',
      peerReviewedOnly: true,
      venueTiers: ['TOP_CONF'],
      yearFrom: 2020,
      yearTo: null,
      minCitations: 50,
      hasCodeOnly: true,
      sortBy: 'FWCI',
      hybrid: false,
    });
    const initial = upsertViewedPaper([], SAMPLE_PAPER, ctx, '2026-12-24T04:00:00Z');
    expect(initial).toHaveLength(1);
    expect(initial[0]?.filterContexts[0]?.summary).toContain('인용≥50');

    const withMemo = initial.map((n) => ({ ...n, bookmarked: true, memo: '핵심 비교 논문' }));
    const revisited = upsertViewedPaper(withMemo, SAMPLE_PAPER, ctx, '2026-12-24T04:05:00Z');
    expect(revisited[0]?.bookmarked).toBe(true);
    expect(revisited[0]?.memo).toBe('핵심 비교 논문');
    expect(revisited[0]?.filterContexts).toHaveLength(1);

    const withLens = attachLensToNotes(revisited, {
      paperId: 42,
      sourceMode: 'ABSTRACT_ONLY',
      schemaVersion: 1,
      promptVersion: 'lens-v1.0',
      modelName: 'gemini-helium',
      omittedAxes: [],
      axes: {
        FRAMING: {
          status: 'VERIFIED',
          headline: '지식 외부화로 환각 완화',
          evidence: [{ sectionTitle: 'Abstract', sentenceId: 'sec0_s01', verbatimQuote: 'RAG grounds generation.', matchScore: 1.0 }],
        },
      },
    });
    expect(withLens[0]?.lens?.axes[0]?.axis).toBe('FRAMING');
    expect(withLens[0]?.lens?.axes[0]?.summary).toBe('지식 외부화로 환각 완화');

    const md = formatNotesAsMarkdown(withLens);
    expect(md).toContain('# CiteLens 연구 노트 내보내기');
    expect(md).toContain('★ Retrieval-Augmented Generation');
    expect(md).toContain('핵심 비교 논문');
    expect(md).toContain('RAG grounds generation.');

    const bib = formatNotesAsBibtex(withLens);
    expect(bib).toContain('@inproceedings{');
    expect(bib).not.toContain('{Survey}');

    const csv = formatNotesAsCsv(withLens);
    expect(csv.startsWith('\uFEFF')).toBe(true);
    expect(csv).toContain('"Retrieval-Augmented Generation, ""NLP"" {Survey}"');

    const json = JSON.parse(formatNotesAsJson(withLens)) as Array<{ paperId: number }>;
    expect(json[0]?.paperId).toBe(42);

    // No-op reference stability guards (prevents infinite React useEffect loops)
    const missingLens = attachLensToNotes(withLens, {
      paperId: 999,
      sourceMode: 'ABSTRACT_ONLY',
      schemaVersion: 1,
      promptVersion: 'lens-v1.0',
      modelName: 'gemini-helium',
      omittedAxes: [],
      axes: {},
    });
    expect(missingLens).toBe(withLens);

    const sameLens = attachLensToNotes(withLens, {
      paperId: 42,
      sourceMode: 'ABSTRACT_ONLY',
      schemaVersion: 1,
      promptVersion: 'lens-v1.0',
      modelName: 'gemini-helium',
      omittedAxes: [],
      axes: {
        FRAMING: {
          status: 'VERIFIED',
          headline: '지식 외부화로 환각 완화',
          evidence: [{ sectionTitle: 'Abstract', sentenceId: 'sec0_s01', verbatimQuote: 'RAG grounds generation.', matchScore: 1.0 }],
        },
      },
    });
    expect(sameLens).toBe(withLens);
  });
});
