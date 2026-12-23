/**
 * @citelens-id: CL-FLT-CMP-001
 * @citelens-feature: filterassist
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 자연어 입력 3종 필터 프리셋 추천·Dry-Run·FR-101 적용·자동 완화 이력 패널
 * @citelens-reqs: FR-201, FR-202, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-CMP-001.md
 * @citelens-depends-on: CL-FLT-HOK-001, CL-FLT-MDL-001, CL-PPR-MDL-001
 */
import type { FormEvent } from 'react';
import { useFilterAssist } from '@/features/filterassist/hooks/useFilterAssist';
import type { FilterPresetPreview, PresetType } from '@/features/filterassist/model/filterAssistTypes';
import type { AppliedFilterPreset, DomainProfile, PaperSummary } from '@/features/paper/model/paperTypes';

export interface FilterAssistPanelProps {
  readonly onSelectPaper: (paperId: number) => void;
  readonly onApplyPreset?: (preset: AppliedFilterPreset) => void;
  readonly onSelectPaperSummary?: (paper: PaperSummary, presetLabel: string) => void;
}

const PRESET_TITLE: Readonly<Record<PresetType, string>> = {
  FOUNDATIONAL_LINEAGE: '기초 계보 (고인용 선행 연구)',
  RECENT_MOMENTUM: '최신 급상승 (가속도 중심)',
  PRACTICAL_IMPLEMENTATION: '실전 구현 (코드 공개 중심)',
};

let presetApplyCounter = 1;

function toAppliedPreset(
  preset: FilterPresetPreview,
  domainProfile: DomainProfile,
  peerReviewedOnly: boolean
): AppliedFilterPreset {
  const c = preset.criteria;
  presetApplyCounter += 1;
  return {
    applySeq: presetApplyCounter,
    presetType: preset.presetType,
    presetLabel: PRESET_TITLE[preset.presetType],
    query: c.keywords.join(' '),
    domainProfile: domainProfile === 'GENERAL' ? '' : domainProfile,
    peerReviewedOnly,
    venueTiers: c.venueTiers,
    yearFrom: c.yearFrom,
    yearTo: c.yearTo,
    minCitations: c.minCitations > 0 ? c.minCitations : null,
    categories: c.categories,
    hasCodeOnly: c.hasCode === true,
    sortBy: c.sortBy,
  };
}

export function FilterAssistPanel({
  onSelectPaper,
  onApplyPreset,
  onSelectPaperSummary,
}: FilterAssistPanelProps) {
  const s = useFilterAssist();

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void s.runPreview();
  };

  return (
    <section style={{ border: '1px solid #d0d7de', borderRadius: 8, padding: '1rem', marginTop: 16 }}>
      <h2 style={{ marginTop: 0 }}>자연어 필터 프리셋 추천 & Dry-Run (`FR-201` ~ `FR-203`)</h2>
      <form onSubmit={handleSubmit} style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
        <input
          type="text"
          aria-label="연구 질문 입력"
          placeholder="예: RAG 검색 정확도 개선을 위한 핵심 논문과 최신 코드 공개 연구"
          value={s.question}
          onChange={(e) => s.setQuestion(e.target.value)}
          style={{ flex: '1 1 320px', padding: '6px 8px' }}
        />
        <select
          aria-label="추천 분야 프로파일"
          value={s.domainProfile}
          onChange={(e) => s.setDomainProfile(e.target.value as DomainProfile)}
        >
          <option value="CS_AI">CS / AI</option>
          <option value="BIOMED_HEALTH">의학 / 바이오 (확장)</option>
          <option value="GENERAL">전 분야</option>
        </select>
        <label style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: 13 }}>
          <input
            type="checkbox"
            checked={s.peerReviewedOnly}
            onChange={(e) => s.setPeerReviewedOnly(e.target.checked)}
          />
          동료심사 논문만 보기
        </label>
        <button type="submit" disabled={s.loading}>
          {s.loading ? '분석 중...' : '프리셋 3종 추천 + Dry-Run'}
        </button>
      </form>

      {s.errorMessage && <p role="alert">{s.errorMessage}</p>}

      {s.data && (
        <div style={{ marginTop: 12 }}>
          {s.data.degradedMode && (
            <div role="status" style={{ padding: '6px 10px', marginBottom: 10, borderRadius: 6, background: '#fff8c5', border: '1px solid #9a6700', fontSize: 12 }}>
              규칙 기반 폴백 모드(LLM 장애 격리 동작) · 프롬프트 {s.data.promptVersion}
            </div>
          )}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, minmax(0, 1fr))', gap: 12 }}>
            {s.data.presets.map((preset) => (
              <article key={preset.presetType} style={{ border: '1px solid #d8dee4', borderRadius: 6, padding: 10, display: 'grid', gap: 6 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 4 }}>
                  <strong style={{ fontSize: 14 }}>{PRESET_TITLE[preset.presetType]}</strong>
                  <span style={{ fontSize: 11, padding: '1px 6px', borderRadius: 10, background: preset.cacheHit ? '#dafbe1' : '#ddf4ff' }}>
                    {preset.cacheHit ? 'HIT' : preset.countMode}
                  </span>
                </div>
                <p style={{ margin: 0, fontSize: 12, color: '#57606a' }}>{preset.rationale}</p>
                <div style={{ fontSize: 12, display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  <span>예상 {preset.estimatedCount}편</span>
                  <span style={{ color: '#6e7781' }}>프리프린트 제외 {preset.excludedPreprintCount}</span>
                  <span style={{ color: '#cf222e' }}>철회 제외 {preset.excludedRetractedCount}</span>
                </div>
                {preset.relaxationHistory.length > 0 && (
                  <div style={{ fontSize: 11, background: '#fff8c5', padding: '4px 6px', borderRadius: 4 }}>
                    자동 완화 {preset.relaxationHistory.length}회
                    {preset.fallbackBroadened ? ' (범위 확장)' : ''}
                  </div>
                )}
                {preset.yearlyDistribution.length > 0 && (
                  <div style={{ fontSize: 11, color: '#57606a' }}>
                    연도 분포: {preset.yearlyDistribution.map((y) => `${y.year}(${y.count})`).join(' · ')}
                  </div>
                )}
                {onApplyPreset && (
                  <button
                    type="button"
                    onClick={() => onApplyPreset(toAppliedPreset(preset, s.domainProfile, s.peerReviewedOnly))}
                    style={{ padding: '4px 8px', fontSize: 12, cursor: 'pointer', background: '#0969da', color: '#fff', border: 'none', borderRadius: 4 }}
                  >
                    이 조건을 검색에 적용
                  </button>
                )}
                <ul style={{ listStyle: 'none', padding: 0, margin: 0, display: 'grid', gap: 4 }}>
                  {preset.samplePapers.map((paper) => (
                    <li key={paper.paperId}>
                      <button
                        type="button"
                        onClick={() => {
                          onSelectPaper(paper.paperId);
                          onSelectPaperSummary?.(paper, PRESET_TITLE[preset.presetType]);
                        }}
                        style={{ background: 'none', border: 'none', padding: 0, textAlign: 'left', cursor: 'pointer', fontSize: 12, color: '#0969da' }}
                      >
                        {paper.title} ({paper.publishedYear})
                      </button>
                    </li>
                  ))}
                </ul>
              </article>
            ))}
          </div>
        </div>
      )}
    </section>
  );
}
