import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { TranslatePipe } from '@ngx-translate/core';
import { debounceTime, distinctUntilChanged, Subject } from 'rxjs';
import { IamStore } from '../../../../iam/application/iam.store';
import { LibraryStore } from '../../../application/library.store';

const RESOURCE_AREAS = ['Mainframe', 'Distribuido', 'Transversal'] as const;
type ResourceKind = 'Video' | 'Enlace';

@Component({
  selector: 'app-resource-catalog',
  imports: [
    NgTemplateOutlet,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    MatSelectModule,
    TranslatePipe,
  ],
  templateUrl: './resource-catalog.html',
  styleUrl: './resource-catalog.css',
})
export class ResourceCatalog {
  readonly store = inject(LibraryStore);
  readonly iam = inject(IamStore);
  readonly kind = input<ResourceKind | null>(null);
  readonly embedded = input(false);
  readonly areas = RESOURCE_AREAS;
  readonly query = signal('');
  readonly #debouncedQuery = signal('');
  readonly area = signal('');
  readonly #queryChanges = new Subject<string>();
  readonly canManageResources = computed(() => this.iam.hasPermission('change_resource'));
  readonly titleKey = computed(() => {
    if (this.kind() === 'Video') return 'library.catalog.videos-title';
    if (this.kind() === 'Enlace') return 'library.catalog.links-title';
    return 'learning.library.resources-title';
  });

  constructor() {
    this.#queryChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed())
      .subscribe((query) => this.#debouncedQuery.set(query));

    effect(() => {
      const filters = {
        q: this.#debouncedQuery().trim(),
        area: this.area(),
        kind: this.kind(),
        all: this.canManageResources(),
      };
      untracked(() => this.store.loadResources(filters));
    });
  }

  updateQuery(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.query.set(input.value);
    this.#queryChanges.next(input.value);
  }

  clearFilters(): void {
    this.query.set('');
    this.#debouncedQuery.set('');
    this.#queryChanges.next('');
    this.area.set('');
  }

  retry(): void {
    this.store.loadResources({
      q: this.#debouncedQuery().trim(),
      area: this.area(),
      kind: this.kind(),
      all: this.canManageResources(),
    });
  }
}
