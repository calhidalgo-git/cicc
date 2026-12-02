import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { LearningStore } from '../../../application/learning.store';
import { RichContent } from '../../../../shared/presentation/components/rich-content/rich-content';

@Component({
  selector: 'app-lesson-view',
  imports: [RouterLink, MatButtonModule, MatProgressBarModule, MatProgressSpinnerModule, TranslatePipe, RichContent],
  templateUrl: './lesson-view.html',
  styleUrl: './lesson-view.css',
})
export class LessonView {
  readonly store = inject(LearningStore);
  /** Route parameters (withComponentInputBinding). */
  readonly slug = input.required<string>();
  readonly position = input.required<string>();

  readonly lesson = computed(() => {
    const lesson = this.store.lesson();
    return lesson && lesson.learningPathSlug === this.slug() && String(lesson.position) === this.position()
      ? lesson
      : null;
  });

  /** Progress of the path: from its cover when it is loaded. */
  readonly pathPercent = computed(() => {
    const path = this.store.path();
    return path?.slug === this.slug() ? path.percent : null;
  });

  constructor() {
    effect(() => {
      const slug = this.slug();
      const position = Number.parseInt(this.position(), 10);
      // Only the route parameters trigger a load; the store signals read inside do not.
      untracked(() => this.store.loadLesson(slug, Number.isFinite(position) ? position : 0));
      window.scrollTo({ top: 0 });
    });
  }

  complete(): void {
    const lesson = this.lesson();
    if (lesson) {
      this.store.completeLesson(lesson);
    }
  }
}
