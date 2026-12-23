/**
 * @citelens-id: CL-SHR-CMP-002
 * @citelens-feature: shared
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 열람/스크랩 연구 노트 패널(필터 맥락·메모·Markdown/BibTeX 복사·MD/CSV/JSON 다운로드)
 * @citelens-reqs: FR-101, FR-201, FR-301, FR-401
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CMP-002.md
 * @citelens-depends-on: CL-SHR-MDL-002, CL-SHR-MDL-003
 */
import { useState } from 'react';
import type { RecordedPaperNote } from '@/shared/model/researchNotebook';
import {
  formatNotesAsBibtex,
  formatNotesAsCsv,
  formatNotesAsJson,
  formatNotesAsMarkdown,
  formatSingleNoteAsBibtex,
  formatSingleNoteAsMarkdown,
} from '@/shared/model/researchNotebookExport';

export interface ResearchNotebookPanelProps {
  readonly notes: readonly RecordedPaperNote[];
  readonly bookmarkedCount: number;
  readonly onSelectPaper: (paperId: number) => void;
  readonly onToggleBookmark: (paperId: number) => void;
  readonly onUpdateMemo: (paperId: number, memo: string) => void;
  readonly onRemoveNote: (paperId: number) => void;
  readonly onClearUnbookmarked: () => void;
  readonly onClearAll: () => void;
}

async function copyTextSafely(text: string): Promise<boolean> {
  try {
    if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {
    // Fallback below
  }
  try {
    const area = document.createElement('textarea');
    area.value = text;
    area.setAttribute('readonly', 'true');
    area.style.position = 'fixed';
    area.style.left = '-9999px';
    document.body.appendChild(area);
    area.select();
    const ok = document.execCommand('copy');
    document.body.removeChild(area);
    return ok;
  } catch {
    return false;
  }
}

function downloadFile(filename: string, content: string, mimeType: string) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  URL.revokeObjectURL(url);
}

export function ResearchNotebookPanel({
  notes,
  bookmarkedCount,
  onSelectPaper,
  onToggleBookmark,
  onUpdateMemo,
  onRemoveNote,
  onClearUnbookmarked,
  onClearAll,
}: ResearchNotebookPanelProps) {
  const [tab, setTab] = useState<'ALL' | 'BOOKMARKED'>('ALL');
  const [statusMessage, setStatusMessage] = useState<string | null>(null);

  const visible = tab === 'BOOKMARKED' ? notes.filter((n) => n.bookmarked) : notes;

  const handleCopy = async (text: string, label: string) => {
    const ok = await copyTextSafely(text);
    setStatusMessage(ok ? `${label} 클립보드 복사 완료` : '클립보드 복사에 실패했습니다. 다운로드를 이용해 주세요.');
  };

  const handleDownload = (ext: 'md' | 'csv' | 'json') => {
    const stamp = new Date().toISOString().slice(0, 10);
    if (ext === 'md') {
      downloadFile(`citelens-notes-${stamp}.md`, formatNotesAsMarkdown(visible), 'text/markdown;charset=utf-8');
    } else if (ext === 'csv') {
      downloadFile(`citelens-notes-${stamp}.csv`, formatNotesAsCsv(visible), 'text/csv;charset=utf-8');
    } else {
      downloadFile(`citelens-notes-${stamp}.json`, formatNotesAsJson(visible), 'application/json;charset=utf-8');
    }
    setStatusMessage(`${visible.length}편 ${ext.toUpperCase()} 파일 다운로드 시작`);
  };

  return (
    <section className="cl-card">
      <div className="cl-card-header">
        <h2>내 연구 노트 · 기록 / 복사 / 다운로드</h2>
        <div className="cl-filter-row">
          <button type="button" className="cl-btn cl-btn-sm cl-btn-tab" onClick={() => setTab('ALL')} aria-pressed={tab === 'ALL'}>
            전체 열람 기록 ({notes.length})
          </button>
          <button type="button" className="cl-btn cl-btn-sm cl-btn-tab" onClick={() => setTab('BOOKMARKED')} aria-pressed={tab === 'BOOKMARKED'}>
            ★ 스크랩만 ({bookmarkedCount})
          </button>
        </div>
      </div>

      <div className="cl-filter-row" style={{ marginBottom: 10 }}>
        <button type="button" className="cl-btn cl-btn-primary cl-btn-sm" disabled={visible.length === 0} onClick={() => void handleCopy(formatNotesAsMarkdown(visible), 'Markdown')}>
          Markdown 복사
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={visible.length === 0} onClick={() => void handleCopy(formatNotesAsBibtex(visible), 'BibTeX')}>
          BibTeX 복사
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={visible.length === 0} onClick={() => handleDownload('md')}>
          .md 다운로드
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={visible.length === 0} onClick={() => handleDownload('csv')}>
          .csv 다운로드
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={visible.length === 0} onClick={() => handleDownload('json')}>
          .json 다운로드
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={notes.length === 0} onClick={onClearUnbookmarked}>
          비스크랩 정리
        </button>
        <button type="button" className="cl-btn cl-btn-sm" disabled={notes.length === 0} onClick={onClearAll}>
          전체 비우기
        </button>
      </div>

      {statusMessage && <p role="status" className="cl-alert cl-alert-info" style={{ marginBottom: 10 }}>{statusMessage}</p>}

      {visible.length === 0 ? (
        <p className="cl-empty">
          검색·프리셋·의존성 트리에서 논문을 열람하거나 ★ 스크랩하면 필터 조건, 5축 관점, 읽기 순서가 여기에 자동 기록됩니다.
        </p>
      ) : (
        <ul className="cl-list">
          {visible.map((note) => (
            <li key={note.paperId} className="cl-subcard" style={{ display: 'grid', gap: 6 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8, flexWrap: 'wrap' }}>
                <div>
                  <button type="button" className="cl-link-btn" style={{ fontSize: 13.5 }} onClick={() => onSelectPaper(note.paperId)}>
                    {note.title}
                  </button>
                  <div className="cl-meta">
                    {note.publishedYear} · {note.venueTier} · {note.reviewStatus}
                    {note.fwci !== null ? ` · FWCI ${note.fwci.toFixed(2)}` : ''}
                    {note.lens ? ' · 5축 관점 저장됨' : ''}
                    {note.readingOrder.length > 0 ? ` · 읽기 순서 ${note.readingOrder.length}편` : ''}
                  </div>
                </div>
                <div className="cl-filter-row">
                  <button type="button" className="cl-btn cl-btn-sm" onClick={() => onToggleBookmark(note.paperId)}>
                    {note.bookmarked ? '★ 해제' : '☆ 스크랩'}
                  </button>
                  <button type="button" className="cl-btn cl-btn-sm" onClick={() => void handleCopy(formatSingleNoteAsMarkdown(note), '단건 Markdown')}>
                    MD 복사
                  </button>
                  <button type="button" className="cl-btn cl-btn-sm" onClick={() => void handleCopy(formatSingleNoteAsBibtex(note), '단건 BibTeX')}>
                    BibTeX
                  </button>
                  <button type="button" className="cl-btn cl-btn-sm" onClick={() => onRemoveNote(note.paperId)}>
                    삭제
                  </button>
                </div>
              </div>
              {note.filterContexts.length > 0 && (
                <div className="cl-filter-row">
                  {note.filterContexts.map((ctx, idx) => (
                    <span key={`${ctx.source}-${ctx.label}-${idx}`} className="cl-badge cl-badge-neutral">
                      [{ctx.label}] {ctx.summary}
                    </span>
                  ))}
                </div>
              )}
              <input
                type="text"
                className="cl-input"
                aria-label={`${note.title} 메모`}
                placeholder="한 줄 메모 (자동 저장)"
                value={note.memo}
                onChange={(e) => onUpdateMemo(note.paperId, e.target.value)}
                style={{ width: '100%', fontSize: 12 }}
              />
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
