import { computed, inject, Injectable, Signal, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { retry } from 'rxjs';
import { ContentApi } from '../infrastructure/content-api';
import { Section } from '../domain/model/section.entity';
import { SectionPage } from '../domain/model/section-page.entity';

@Injectable({
  providedIn: 'root',
})
export class ContentStore {
  readonly #contentApi = inject(ContentApi);
  readonly #sectionsSignal = signal<Section[]>([]);
  readonly sections = this.#sectionsSignal.asReadonly();
  readonly sectionCount = computed(() => this.sections().length);
  readonly #pageSignal = signal<SectionPage | null>(null);
  readonly page = this.#pageSignal.asReadonly();
  readonly #loadingSignal = signal<boolean>(false);
  readonly loading = this.#loadingSignal.asReadonly();
  readonly #errorSignal = signal<string | null>(null);
  readonly error = this.#errorSignal.asReadonly();

  constructor() {
    this.#loadSections();
  }

  getSectionBySlug(slug: string): Signal<Section | undefined> {
    return computed(() => this.sections().find((section) => section.slug === slug));
  }

  loadSectionPage(slug: string): void {
    this.#pageSignal.set(null);
    this.#errorSignal.set(null);
    this.#contentApi.getSectionPage(slug).subscribe({
      next: (page) => this.#pageSignal.set(page),
      error: (err: HttpErrorResponse) =>
        this.#errorSignal.set(this.#formatError(err, 'content.error.load-page')),
    });
  }

  reset(): void {
    this.#sectionsSignal.set([]);
    this.#pageSignal.set(null);
  }

  reload(): void {
    this.#loadSections();
  }

  #loadSections(): void {
    this.#loadingSignal.set(true);
    this.#contentApi
      .getSections()
      .pipe(retry(2))
      .subscribe({
        next: (sections) => {
          this.#sectionsSignal.set(sections);
          this.#loadingSignal.set(false);
        },
        error: (err: HttpErrorResponse) => {
          this.#errorSignal.set(this.#formatError(err, 'content.error.load-navigation'));
          this.#loadingSignal.set(false);
        },
      });
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'content.error.forbidden';
    if (error.status === 404) return 'content.error.not-found';
    return fallback;
  }
}
