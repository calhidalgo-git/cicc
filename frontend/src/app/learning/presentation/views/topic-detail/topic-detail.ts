import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { ContentStore } from '../../../../content/application/content.store';
import { LearningStore } from '../../../application/learning.store';
import { RichContent } from '../../../../shared/presentation/components/rich-content/rich-content';

@Component({
  selector: 'app-topic-detail',
  imports: [RouterLink, MatProgressBarModule, MatProgressSpinnerModule, TranslatePipe, RichContent],
  templateUrl: './topic-detail.html',
  styleUrl: './topic-detail.css',
})
export class TopicDetail {
  readonly content = inject(ContentStore);
  readonly learning = inject(LearningStore);
  readonly slug = input.required<string>();
  readonly topic = computed(() => this.learning.topics().find((item) => item.slug === this.slug()));

  constructor() {
    effect(() => {
      const slug = this.slug();
      untracked(() => this.content.loadSectionPage(slug));
    });
    this.learning.loadTopics();
  }

  retry(): void {
    this.content.loadSectionPage(this.slug());
    this.learning.loadTopics();
  }
}
