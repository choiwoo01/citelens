import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { TreeEdgeContextCard } from '@/features/dependencytree/components/TreeEdgeContextCard';
import type { CitationStance } from '@/features/dependencytree/model/treeTypes';

describe('TreeEdgeContextCard', () => {
  afterEach(() => cleanup());

  it('returns null when edge is null and renders stance badges, empty snippets, and fallback titles', () => {
    const empty = render(<TreeEdgeContextCard edge={null} nodes={[]} onClose={vi.fn()} />);
    expect(empty.container.innerHTML).toBe('');
    empty.unmount();

    const stances: Array<[CitationStance, RegExp]> = [
      ['CONTRASTING', /반박\/대조 \(CONTRASTING\)/],
      ['SUPPORTING', /지지 \(SUPPORTING\)/],
      ['MENTIONING', /단순 언급 \(MENTIONING\)/],
      ['UNCLASSIFIED', /미분류 \(UNCLASSIFIED\)/],
    ];
    for (const [citationStance, pattern] of stances) {
      const onClose = vi.fn();
      render(
        <TreeEdgeContextCard
          edge={{
            citingPaperId: 2,
            citedPaperId: 1,
            edgeRole: 'PRIMARY',
            weight: 0.91,
            dependencyReason: 'METHOD_EXTENSION',
            isInfluential: true,
            citationStance,
            citationContexts: citationStance === 'CONTRASTING' ? ['Unlike the baseline, our router cuts latency.'] : [],
          }}
          nodes={[]}
          onClose={onClose}
        />
      );
      expect(screen.getByText(pattern)).toBeTruthy();
      expect(screen.getByText('#2')).toBeTruthy();
      expect(screen.getByText('#1')).toBeTruthy();
      if (citationStance === 'CONTRASTING') {
        expect(screen.getByText(/Unlike the baseline/)).toBeTruthy();
      } else {
        expect(screen.getByText(/아직 수집된 인용 문맥 스니펫이 없습니다/)).toBeTruthy();
      }
      fireEvent.click(screen.getByRole('button', { name: '닫기' }));
      expect(onClose).toHaveBeenCalledTimes(1);
      cleanup();
    }
  });
});
