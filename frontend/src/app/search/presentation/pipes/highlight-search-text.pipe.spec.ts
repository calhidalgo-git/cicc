import { describe, expect, it } from 'vitest';
import { HighlightSearchTextPipe } from './highlight-search-text.pipe';

describe('HighlightSearchTextPipe', () => {
  const pipe = new HighlightSearchTextPipe();

  it('highlights all case-insensitive matches without producing HTML', () => {
    expect(pipe.transform('Batch y batch', 'batch')).toEqual([
      { text: 'Batch', match: true },
      { text: ' y ', match: false },
      { text: 'batch', match: true },
    ]);
  });

  it('returns the original text when there is no match', () => {
    expect(pipe.transform('Mainframe', 'batch')).toEqual([{ text: 'Mainframe', match: false }]);
  });
});
