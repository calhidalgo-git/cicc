import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { LearningPath } from '../domain/model/learning-path.entity';
import { LearningPathDetail } from '../domain/model/learning-path-detail.entity';
import { Lesson } from '../domain/model/lesson.entity';
import { LessonSummary } from '../domain/model/lesson-summary.entity';
import { KnowledgeTopic } from '../domain/model/knowledge-topic.entity';
import { LearningPathAssembler } from './learning-assembler';
import {
  LearningPathDetailResource,
  LearningPathResource,
  LessonDetailResource,
  LessonSummaryResource,
  KnowledgeTopicResource,
} from './learning-response';

@Injectable({
  providedIn: 'root',
})
export class LearningApi extends BaseApi {
  readonly #assembler = new LearningPathAssembler();
  readonly #paths = `${environment.platformProviderApiBaseUrl}${environment.platformProviderLearningPathsEndpointPath}`;
  readonly #lessons = `${environment.platformProviderApiBaseUrl}${environment.platformProviderLessonsEndpointPath}`;
  readonly #topics = `${environment.platformProviderApiBaseUrl}${environment.platformProviderKnowledgeTopicsEndpointPath}`;

  getPaths(): Observable<LearningPath[]> {
    return this.http
      .get<LearningPathResource[]>(this.#paths)
      .pipe(map((resources) => resources.map((resource) => this.#assembler.toEntityFromResource(resource))));
  }

  getPath(slug: string): Observable<LearningPathDetail> {
    return this.http
      .get<LearningPathDetailResource>(`${this.#paths}/${encodeURIComponent(slug)}`)
      .pipe(map((resource) => this.#assembler.toDetailFromResource(resource)));
  }

  getLesson(slug: string, position: number): Observable<Lesson> {
    return this.http
      .get<LessonDetailResource>(`${this.#paths}/${encodeURIComponent(slug)}/lessons/${position}`)
      .pipe(map((resource) => this.#assembler.toLessonFromResource(resource)));
  }

  getLessons(): Observable<LessonSummary[]> {
    return this.http
      .get<LessonSummaryResource[]>(this.#lessons)
      .pipe(map((resources) => resources.map((resource) => this.#assembler.toLessonSummaryFromResource(resource))));
  }

  getKnowledgeTopics(): Observable<KnowledgeTopic[]> {
    return this.http
      .get<KnowledgeTopicResource[]>(this.#topics)
      .pipe(map((resources) => this.#assembler.toKnowledgeTopics(resources)));
  }

  updatePathTopic(pathId: number, topic: string | null): Observable<void> {
    return this.http
      .put<unknown>(`${this.#paths}/${pathId}/topic`, { topic })
      .pipe(map(() => undefined));
  }

  completeLesson(lessonId: number): Observable<void> {
    return this.http.post<unknown>(`${this.#lessons}/${lessonId}/completions`, {}).pipe(map(() => undefined));
  }
}
