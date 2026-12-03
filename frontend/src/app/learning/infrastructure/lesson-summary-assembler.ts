import { LessonSummary } from '../domain/model/lesson-summary.entity';
import { LessonSummaryResource } from './lesson-summary-response';

export class LessonSummaryAssembler {
  toEntityFromResource(resource: LessonSummaryResource): LessonSummary {
    return new LessonSummary({
      id: resource.id,
      learningPathSlug: resource.learningPathSlug,
      learningPathTitle: resource.learningPathTitle,
      position: resource.position,
      title: resource.title,
      completed: resource.completed,
    });
  }
}
