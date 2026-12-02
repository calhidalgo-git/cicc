import { Component, effect, inject, input, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { LearningStore } from '../../../application/learning.store';
import { RichContent } from '../../../../shared/presentation/components/rich-content/rich-content';

@Component({
  selector: 'app-path-detail',
  imports: [RouterLink, MatButtonModule, MatProgressBarModule, MatProgressSpinnerModule, TranslatePipe, RichContent],
  templateUrl: './path-detail.html',
  styleUrl: './path-detail.css',
})
export class PathDetail {
  readonly store = inject(LearningStore);
  /** Route parameter (withComponentInputBinding). */
  readonly slug = input.required<string>();

  constructor() {
    effect(() => {
      const slug = this.slug();
      untracked(() => this.store.loadPath(slug));
    });
  }
}
