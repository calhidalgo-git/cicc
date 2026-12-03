import { Component, effect, inject, input, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { TranslatePipe } from '@ngx-translate/core';
import { LearningStore } from '../../../application/learning.store';
import { RichContent } from '../../../../shared/presentation/components/rich-content/rich-content';
import { IamStore } from '../../../../iam/application/iam.store';

@Component({
  selector: 'app-path-detail',
  imports: [
    RouterLink,
    MatButtonModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    MatFormFieldModule,
    MatSelectModule,
    TranslatePipe,
    RichContent,
  ],
  templateUrl: './path-detail.html',
  styleUrl: './path-detail.css',
})
export class PathDetail {
  readonly store = inject(LearningStore);
  readonly iam = inject(IamStore);
  /** Route parameter (withComponentInputBinding). */
  readonly slug = input.required<string>();

  constructor() {
    effect(() => {
      const slug = this.slug();
      untracked(() => this.store.loadPath(slug));
    });
    effect(() => {
      if (this.iam.hasPermission('change_learningpath')) {
        untracked(() => this.store.loadTopics());
      }
    });
  }

  changeTopic(topic: string): void {
    const path = this.store.path();
    if (path) this.store.updatePathTopic(path, topic || null);
  }
}
