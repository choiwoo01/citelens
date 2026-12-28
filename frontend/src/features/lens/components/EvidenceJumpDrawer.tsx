/**
 * @citelens-id: CL-LNS-CMP-002
 * @citelens-feature: lens
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 원문 문장 전후 문맥 하이라이트 및 안전 OA 링크를 표시하는 Evidence Jump 드로어
 * @citelens-reqs: FR-402, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-CMP-002.md
 * @citelens-depends-on: CL-LNS-MDL-001
 */
import { useEffect, useRef } from 'react';
import type { EvidenceSnippet } from '@/features/lens/model/lensTypes';

export interface EvidenceJumpDrawerProps {
  readonly axisLabel: string;
  readonly evidence: EvidenceSnippet | null;
  readonly onClose: () => void;
}

function getSafeExternalUrl(raw?: string | null): string | null {
  if (!raw) {
    return null;
  }
  for (let i = 0; i < raw.length; i++) {
    const code = raw.charCodeAt(i);
    if (code < 0x20 || code === 0x7f) {
      return null;
    }
  }
  const trimmed = raw.trim();
  if (!trimmed || trimmed.includes(' ')) {
    return null;
  }
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
      return null;
    }
    if (!parsed.hostname || parsed.username || parsed.password) {
      return null;
    }
    return parsed.href;
  } catch {
    return null;
  }
}

export function EvidenceJumpDrawer({ axisLabel, evidence, onClose }: EvidenceJumpDrawerProps) {
  const closeBtnRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!evidence) {
      return;
    }
    const previousFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    closeBtnRef.current?.focus();
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
      if (previousFocused && document.contains(previousFocused)) {
        previousFocused.focus();
      }
    };
  }, [evidence, onClose]);

  if (!evidence) {
    return null;
  }

  const safeUrl = getSafeExternalUrl(evidence.oaSourceUrl);

  return (
    <div className="cl-drawer-backdrop" onClick={onClose}>
      <aside
        role="dialog"
        aria-modal="true"
        aria-label="원문 근거 상세 보기"
        className="cl-drawer-panel"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="cl-card-header" style={{ marginBottom: 8 }}>
          <div>
            <h3 style={{ margin: 0, fontSize: 15 }}>원문 근거 문맥 (Evidence Jump)</h3>
            <span className="cl-meta">
              {axisLabel} · [{evidence.sentenceId}] {evidence.sectionTitle} · 매칭 {Math.round(evidence.matchScore * 100)}%
            </span>
          </div>
          <button ref={closeBtnRef} type="button" className="cl-btn cl-btn-sm" onClick={onClose} aria-label="근거 드로어 닫기">
            닫기 ✕
          </button>
        </div>

        <div className="cl-evidence-context">
          {evidence.contextBefore && (
            <p className="cl-evidence-neighbor">{evidence.contextBefore}</p>
          )}
          <p className="cl-evidence-focus">
            <mark className="cl-evidence-mark">{evidence.verbatimQuote}</mark>
          </p>
          {evidence.contextAfter && (
            <p className="cl-evidence-neighbor">{evidence.contextAfter}</p>
          )}
          {!evidence.contextBefore && !evidence.contextAfter && (
            <p className="cl-meta" style={{ margin: '6px 0 0' }}>
              * 동일 섹션 내 인접 문맥이 없는 경계 문장입니다.
            </p>
          )}
        </div>

        <div className="cl-filter-row" style={{ marginTop: 12 }}>
          {safeUrl ? (
            <a href={safeUrl} target="_blank" rel="noopener noreferrer" className="cl-btn cl-btn-primary cl-btn-sm">
              오픈액세스 원문 열기 ↗
            </a>
          ) : (
            <span className="cl-meta">제공된 안전 오픈액세스 원문 링크가 없습니다.</span>
          )}
        </div>
      </aside>
    </div>
  );
}
