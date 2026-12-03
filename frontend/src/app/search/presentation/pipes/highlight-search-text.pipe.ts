import { Pipe, PipeTransform } from '@angular/core';

export interface SearchTextPart {
  text: string;
  match: boolean;
}

@Pipe({
  name: 'highlightSearchText',
  standalone: true,
})
export class HighlightSearchTextPipe implements PipeTransform {
  transform(text: string, query: string): SearchTextPart[] {
    const term = query.trim();
    if (!term) return [{ text, match: false }];

    const source = text.toLocaleLowerCase();
    const needle = term.toLocaleLowerCase();
    const parts: SearchTextPart[] = [];
    let cursor = 0;
    while (cursor < text.length) {
      const matchAt = source.indexOf(needle, cursor);
      if (matchAt < 0) break;
      if (matchAt > cursor) parts.push({ text: text.slice(cursor, matchAt), match: false });
      parts.push({ text: text.slice(matchAt, matchAt + term.length), match: true });
      cursor = matchAt + term.length;
    }
    if (cursor < text.length) parts.push({ text: text.slice(cursor), match: false });
    return parts.length ? parts : [{ text, match: false }];
  }
}
