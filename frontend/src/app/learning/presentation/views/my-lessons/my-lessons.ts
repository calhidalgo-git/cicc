import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { LearningStore } from '../../../application/learning.store';
import { LessonSummary } from '../../../domain/model/lesson-summary.entity';

type LessonFilter = 'all' | 'pending' | 'completed';

interface PathGroup {
  slug: string;
  title: string;
  lessons: LessonSummary[];
}

@Component({
  selector: 'app-my-lessons',
  imports: [RouterLink, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './my-lessons.html',
  styleUrl: './my-lessons.css',
})
export class MyLessons implements OnInit {
  readonly store = inject(LearningStore);
  readonly filters: LessonFilter[] = ['all', 'pending', 'completed'];
  readonly filter = signal<LessonFilter>('all');

  readonly groups = computed<PathGroup[]>(() => {
    const groups = new Map<string, PathGroup>();
    for (const lesson of this.store.lessons()) {
      if (this.filter() === 'pending' && lesson.completed) continue;
      if (this.filter() === 'completed' && !lesson.completed) continue;
      let group = groups.get(lesson.learningPathSlug);
      if (!group) {
        group = { slug: lesson.learningPathSlug, title: lesson.learningPathTitle, lessons: [] };
        groups.set(lesson.learningPathSlug, group);
      }
      group.lessons.push(lesson);
    }
    return [...groups.values()];
  });

  ngOnInit(): void {
    this.store.loadLessons();
  }

  setFilter(filter: LessonFilter): void {
    this.filter.set(filter);
  }
}
