import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { SearchResults } from '../domain/model/search-results';
import { SearchApi } from '../infrastructure/search-api';

const emptyResults = (query: string): SearchResults => ({
  query,
  resources: [],
  lessons: [],
  paths: [],
  theory: [],
  assessments: [],
});

@Injectable({
  providedIn: 'root',
})
export class SearchStore {
  readonly #api = inject(SearchApi);
  #sessionGeneration = 0;
  #requestId = 0;

  readonly #querySignal = signal('');
  readonly query = this.#querySignal.asReadonly();
  readonly #resultsSignal = signal<SearchResults | null>(null);
  readonly results = this.#resultsSignal.asReadonly();
  readonly #loadingSignal = signal(false);
  readonly loading = this.#loadingSignal.asReadonly();
  readonly #errorSignal = signal<string | null>(null);
  readonly error = this.#errorSignal.asReadonly();

  search(query: string): void {
    const text = query.trim();
    this.#querySignal.set(text);
    this.#errorSignal.set(null);
    const requestId = ++this.#requestId;
    if (!text) {
      this.#resultsSignal.set(emptyResults(''));
      this.#loadingSignal.set(false);
      return;
    }

    const generation = this.#sessionGeneration;
    this.#loadingSignal.set(true);
    this.#api.search(text).subscribe({
      next: (results) => {
        if (!this.#isCurrentRequest(generation, requestId)) return;
        this.#resultsSignal.set(results);
        this.#loadingSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentRequest(generation, requestId)) return;
        this.#errorSignal.set(this.#formatError(error));
        this.#loadingSignal.set(false);
      },
    });
  }

  reset(): void {
    this.#sessionGeneration += 1;
    this.#requestId += 1;
    this.#querySignal.set('');
    this.#resultsSignal.set(null);
    this.#loadingSignal.set(false);
    this.#errorSignal.set(null);
  }

  #isCurrentRequest(generation: number, requestId: number): boolean {
    return generation === this.#sessionGeneration && requestId === this.#requestId;
  }

  #formatError(error: HttpErrorResponse): string {
    if (error.status === 403) return 'global-search.error.forbidden';
    return 'global-search.error.search';
  }
}
