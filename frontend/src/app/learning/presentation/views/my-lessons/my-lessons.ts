import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { LearningStore } from '../../../application/learning.store';
import { LessonSummary } from '../../../domain/model/lesson-summary.entity';

type LessonFilter = 'all' | 'pending' | 'completed';

interface LessonGroup {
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
  readonly filter = signal<LessonFilter>('all');

  readonly groups = computed<LessonGroup[]>(() => {
    const groups = new Map<string, LessonGroup>();
    for (const lesson of this.store.myLessons()) {
      const group = groups.get(lesson.learningPathSlug) ?? {
        slug: lesson.learningPathSlug,
        title: lesson.learningPathTitle,
        lessons: [],
      };
      group.lessons.push(lesson);
      groups.set(lesson.learningPathSlug, group);
    }
    return [...groups.values()]
      .map((group) => ({
        ...group,
        lessons: group.lessons
          .filter((lesson) => this.filter() === 'all' || lesson.completed === (this.filter() === 'completed'))
          .sort((a, b) => a.position - b.position),
      }))
      .filter((group) => group.lessons.length > 0);
  });

  ngOnInit(): void {
    this.store.loadMyLessons();
  }
}
