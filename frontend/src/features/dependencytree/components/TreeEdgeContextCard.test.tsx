import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { TreeEdgeContextCard } from '@/features/dependencytree/components/TreeEdgeContextCard';

describe('TreeEdgeContextCard', () => {
  afterEach(() => cleanup());

  it('renders stance badge, snippets, and triggers close', () => {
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
          citationStance: 'CONTRASTING',
          citationContexts: ['Unlike the baseline, our router cuts latency.'],
        }}
        nodes={[
          { paperId: 1, title: 'Baseline Paper', publishedYear: 2020, venueTier: 'TOP_CONF', reviewStatus: 'VERIFIED_HIGH', documentType: 'CONFERENCE_MAIN', fwci: 3.1, depth: 1, readingOrderRank: 1, hasCode: false, influentialCitations: 40 },
          { paperId: 2, title: 'Follow-up Paper', publishedYear: 2024, venueTier: 'TOP_CONF', reviewStatus: 'VERIFIED_HIGH', documentType: 'CONFERENCE_MAIN', fwci: 2.0, depth: 0, readingOrderRank: 2, hasCode: true, influentialCitations: 15 },
        ]}
        onClose={onClose}
      />
    );

    expect(screen.getByText(/반박\/대조 \(CONTRASTING\)/)).toBeTruthy();
    expect(screen.getByText(/Unlike the baseline, our router cuts latency./)).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: '닫기' }));
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});
