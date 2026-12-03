import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { distinctUntilChanged, map } from 'rxjs';
import { SearchStore } from '../../../application/search.store';
import { HighlightSearchTextPipe } from '../../pipes/highlight-search-text.pipe';

@Component({
  selector: 'app-search-results',
  imports: [
    FormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    TranslatePipe,
    HighlightSearchTextPipe,
  ],
  templateUrl: './search-results.html',
  styleUrl: './search-results.css',
})
export class SearchResultsView {
  readonly store = inject(SearchStore);
  readonly #route = inject(ActivatedRoute);
  readonly #router = inject(Router);
  readonly query = signal('');
  readonly totalCount = computed(() => {
    const results = this.store.results();
    return results
      ? results.resources.length +
          results.lessons.length +
          results.paths.length +
          results.theory.length +
          results.assessments.length
      : 0;
  });

  constructor() {
    this.#route.queryParamMap
      .pipe(
        map((params) => params.get('q') ?? ''),
        distinctUntilChanged(),
        takeUntilDestroyed(),
      )
      .subscribe((query) => {
        this.query.set(query);
        this.store.search(query);
      });
  }

  submitQuery(): void {
    const query = this.query().trim();
    const currentQuery = this.#route.snapshot.queryParamMap.get('q') ?? '';
    if (!query) {
      if (currentQuery) void this.#router.navigate(['/search']);
      else this.store.search('');
      return;
    }
    if (query === currentQuery) {
      this.store.search(query);
      return;
    }
    void this.#router.navigate(['/search'], { queryParams: { q: query } });
  }
}
