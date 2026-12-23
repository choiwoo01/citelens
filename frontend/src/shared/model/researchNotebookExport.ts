/**
 * @citelens-id: CL-SHR-MDL-003
 * @citelens-feature: shared
 * @citelens-layer: model
 * @citelens-pattern: PureFormatter
 * @citelens-role: 연구 노트 Markdown·BibTeX·CSV(UTF-8 BOM)·JSON 순수 직렬화 내보내기 유틸
 * @citelens-reqs: FR-101, FR-201, FR-301, FR-401
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-MDL-003.md
 * @citelens-depends-on: CL-SHR-MDL-002
 */
import type { RecordedPaperNote } from '@/shared/model/researchNotebook';

function escapeCsvCell(value: string): string {
  if (/[",\r\n]/.test(value)) {
    return `"${value.replace(/"/g, '""')}"`;
  }
  return value;
}

function sanitizeBibtexKey(note: RecordedPaperNote): string {
  const slug = note.title
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '')
    .slice(0, 14);
  return `${slug || 'paper'}${note.publishedYear}_${note.paperId}`;
}

function escapeBibtexText(value: string): string {
  return value.replace(/[{}]/g, '');
}

export function formatSingleNoteAsMarkdown(note: RecordedPaperNote): string {
  const lines: string[] = [];
  lines.push(`## ${note.bookmarked ? '★ ' : ''}${note.title} (${note.publishedYear})`);
  const metaParts = [
    `ID: ${note.paperId}`,
    `신뢰 등급: ${note.reviewStatus}`,
    `학회 등급: ${note.venueTier}`,
    note.fwci !== null ? `FWCI: ${note.fwci.toFixed(2)}` : null,
    `인용: ${note.citationCount}`,
    note.primaryRepoUrl ? `코드: ${note.primaryRepoUrl}` : note.hasCode ? '코드: 공개' : null,
  ].filter((part): part is string => part !== null);
  lines.push(`- ${metaParts.join(' | ')}`);

  if (note.filterContexts.length > 0) {
    const ctxText = note.filterContexts.map((c) => `${c.label} (${c.summary})`).join('; ');
    lines.push(`- 탐색 필터: ${ctxText}`);
  }
  if (note.memo.trim().length > 0) {
    lines.push(`- 메모: ${note.memo.trim()}`);
  }
  if (note.lens) {
    lines.push(`- 5축 저자 관점 (${note.lens.sourceMode} · ${note.lens.modelName} · ${note.lens.promptVersion}):`);
    for (const axis of note.lens.axes) {
      lines.push(`  - **${axis.axis}** (${axis.status}): ${axis.summary}`);
      for (const quote of axis.quotes) {
        lines.push(`    - 근거: ${quote}`);
      }
    }
  }
  if (note.readingOrder.length > 0) {
    const order = note.readingOrder
      .map((step, idx) => `${idx + 1}. ${step.title} (${step.publishedYear}, ${step.reviewStatus})`)
      .join(' → ');
    lines.push(`- 추천 읽기 순서: ${order}`);
  }
  return lines.join('\n');
}

export function formatNotesAsMarkdown(notes: readonly RecordedPaperNote[]): string {
  const header = [
    '# CiteLens 연구 노트 내보내기',
    `총 ${notes.length}편 (스크랩 ${notes.filter((n) => n.bookmarked).length}편)`,
    '',
  ];
  return [...header, ...notes.map((n) => `${formatSingleNoteAsMarkdown(n)}\n`)].join('\n');
}

export function formatSingleNoteAsBibtex(note: RecordedPaperNote): string {
  const entryType = note.venueTier === 'TOP_CONF' ? 'inproceedings' : 'article';
  const key = sanitizeBibtexKey(note);
  const venueField = note.venueTier === 'TOP_CONF' ? 'booktitle' : 'journal';
  const venueValue = escapeBibtexText(note.venueRaw ?? note.venueTier);
  const lines = [
    `@${entryType}{${key},`,
    `  title = {${escapeBibtexText(note.title)}},`,
    `  year = {${note.publishedYear}},`,
    `  ${venueField} = {${venueValue}},`,
    note.primaryRepoUrl ? `  url = {${escapeBibtexText(note.primaryRepoUrl)}},` : null,
    `  note = {CiteLens paperId=${note.paperId}, reviewStatus=${note.reviewStatus}}`,
    '}',
  ].filter((line): line is string => line !== null);
  return lines.join('\n');
}

export function formatNotesAsBibtex(notes: readonly RecordedPaperNote[]): string {
  return notes.map(formatSingleNoteAsBibtex).join('\n\n');
}

export function formatNotesAsCsv(notes: readonly RecordedPaperNote[]): string {
  const headers = [
    'paperId',
    'bookmarked',
    'title',
    'publishedYear',
    'venueTier',
    'reviewStatus',
    'fwci',
    'citationCount',
    'hasCode',
    'filterContexts',
    'memo',
    'lensSourceMode',
    'viewedAt',
  ];
  const rows = notes.map((n) =>
    [
      String(n.paperId),
      n.bookmarked ? 'true' : 'false',
      n.title,
      String(n.publishedYear),
      n.venueTier,
      n.reviewStatus,
      n.fwci !== null ? n.fwci.toFixed(2) : '',
      String(n.citationCount),
      n.hasCode ? 'true' : 'false',
      n.filterContexts.map((c) => `${c.label} (${c.summary})`).join(' | '),
      n.memo,
      n.lens?.sourceMode ?? '',
      n.viewedAt,
    ]
      .map(escapeCsvCell)
      .join(',')
  );
  return `\uFEFF${[headers.join(','), ...rows].join('\r\n')}`;
}

export function formatNotesAsJson(notes: readonly RecordedPaperNote[]): string {
  return JSON.stringify(notes, null, 2);
}
