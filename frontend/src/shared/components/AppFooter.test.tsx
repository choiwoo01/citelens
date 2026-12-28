import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { AppFooter } from '@/shared/components/AppFooter';

describe('AppFooter', () => {
  afterEach(() => cleanup());

  it('renders mandatory Semantic Scholar attribution link with utm_source=api', () => {
    render(<AppFooter />);
    const link = screen.getByRole('link', { name: 'Semantic Scholar' }) as HTMLAnchorElement;
    expect(link.getAttribute('href')).toBe('https://www.semanticscholar.org/?utm_source=api');
    expect(link.getAttribute('target')).toBe('_blank');
    expect(link.getAttribute('rel')).toContain('noopener');
    expect(link.getAttribute('rel')).toContain('noreferrer');
  });
});
