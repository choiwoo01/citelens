/**
 * @citelens-id: CL-TRE-CMP-002
 * @citelens-feature: dependencytree
 * @citelens-layer: components
 * @citelens-pattern: PresentationalComponent
 * @citelens-role: 의존성 트리 방향 설명·시각 범례·접이식 사용 가이드 컴포넌트
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CMP-002.md
 * @citelens-depends-on: CL-TRE-MDL-001
 */
import type { TreeDirection } from '@/features/dependencytree/model/treeTypes';

export interface DependencyTreeGuideProps {
  readonly direction: TreeDirection;
}

const LEGEND_ITEMS = [
  { label: '최상위 검증', bg: '#dafbe1', border: '#1a7f37' },
  { label: '동료심사', bg: '#ddf4ff', border: '#0969da' },
  { label: '우려 표명', bg: '#fff8c5', border: '#9a6700' },
  { label: '프리프린트', bg: '#eaeef2', border: '#6e7781' },
  { label: '철회됨', bg: '#ffebe9', border: '#cf222e' },
] as const;

export function DependencyTreeGuide({ direction }: DependencyTreeGuideProps) {
  return (
    <div style={{ padding: '0.6rem 0.85rem', borderRadius: 8, background: '#f6f8fa', border: '1px solid #d8dee4', fontSize: 12, display: 'grid', gap: 6 }}>
      <p style={{ margin: 0, color: '#1f2328' }}>
        {direction === 'BACKWARD'
          ? '선행 근거 모드: 기준 논문이 어떤 이전 연구에 기반하는지 거슬러 올라가며 철회·우려·미심사 오염을 검사합니다. (화살표: 인용 논문 → 근거 논문)'
          : '후속 인용 모드: 기준 논문을 인용한 이후 파생 연구 흐름을 로컬 DB 적재 범위 내에서 탐색합니다. (화살표: 기준 논문 → 후속 연구)'}
      </p>
      <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }}>
        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
          <span style={{ width: 12, height: 12, borderRadius: 3, border: '2.5px solid #24292f', display: 'inline-block' }} />
          기준 논문(굵은 테두리)
        </span>
        {LEGEND_ITEMS.map((item) => (
          <span key={item.label} style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
            <span style={{ width: 12, height: 12, borderRadius: 3, background: item.bg, border: `1.5px solid ${item.border}`, display: 'inline-block' }} />
            {item.label}
          </span>
        ))}
        <span style={{ color: '#0969da', fontWeight: 500 }}>── 핵심 경로(PRIMARY)</span>
        <span style={{ color: '#6e7781' }}>┄┄ 교차 참조(CROSS_LINK)</span>
      </div>
      <details>
        <summary style={{ cursor: 'pointer', color: '#0969da', fontWeight: 600 }}>
          사용 가이드: 노드 선택 · 이전/이후 이동 · 추천 읽기 순서
        </summary>
        <ul style={{ margin: '6px 0 0', paddingLeft: 18, color: '#59636e', display: 'grid', gap: 3 }}>
          <li>노드를 한 번 클릭하면 트리가 바뀌지 않고 우측 상세 인스펙터가 열리며 연결 간선이 강조됩니다.</li>
          <li>인스펙터의 <strong>이 논문 중심으로 트리 탐색</strong>을 누르거나 노드를 더블클릭하면 중심이 이동하고 방문 기록에 쌓입니다.</li>
          <li>상단 <strong>◀ 이전 / ▶ 다음</strong> 버튼과 경로 브레드크럼으로 탐색한 논문들을 자유롭게 왕복할 수 있습니다.</li>
          <li>추천 읽기 순서의 <strong>◀ 이전 단계 / ▶ 다음 단계</strong>로 오래된 기초 연구부터 순서대로 훑어보세요.</li>
        </ul>
      </details>
    </div>
  );
}
