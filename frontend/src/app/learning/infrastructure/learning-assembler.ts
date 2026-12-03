import { BaseAssembler } from '../../shared/infrastructure/base-assembler';
import { LearningPath } from '../domain/model/learning-path.entity';
import { LearningPathDetail } from '../domain/model/learning-path-detail.entity';
import { Lesson } from '../domain/model/lesson.entity';
import { LessonSummary } from '../domain/model/lesson-summary.entity';
import { KnowledgeCourse } from '../domain/model/knowledge-course.entity';
import { KnowledgeTopic } from '../domain/model/knowledge-topic.entity';
import {
  LearningPathDetailResource,
  LearningPathResource,
  LearningPathsResponse,
  LessonDetailResource,
  LessonSummaryResource,
  KnowledgeCourseResource,
  KnowledgeTopicResource,
} from './learning-response';

export class LearningPathAssembler
  implements BaseAssembler<LearningPath, LearningPathResource, LearningPathsResponse>
{
  toEntitiesFromResponse(response: LearningPathsResponse): LearningPath[] {
    return response.paths.map((resource) => this.toEntityFromResource(resource));
  }

  toEntityFromResource(resource: LearningPathResource): LearningPath {
    return new LearningPath({
      id: resource.id,
      slug: resource.slug,
      title: resource.title,
      area: resource.area,
      description: resource.description,
      position: resource.position,
      official: resource.official,
      topic: resource.topic ?? null,
      lessonCount: resource.lessonCount,
      completedCount: resource.completedCount,
      percent: resource.percent,
    });
  }

  toResourceFromEntity(entity: LearningPath): LearningPathResource {
    return {
      id: entity.id,
      slug: entity.slug,
      title: entity.title,
      area: entity.area,
      description: entity.description,
      position: entity.position,
      official: entity.official,
      topic: entity.topic,
      lessonCount: entity.lessonCount,
      completedCount: entity.completedCount,
      percent: entity.percent,
    };
  }

  toDetailFromResource(resource: LearningPathDetailResource): LearningPathDetail {
    return new LearningPathDetail({
      id: resource.id,
      slug: resource.slug,
      title: resource.title,
      area: resource.area,
      description: resource.description,
      introHtml: resource.introHtml ?? '',
      official: resource.official,
      topic: resource.topic ?? null,
      lessons: [...resource.lessons].sort((a, b) => a.position - b.position),
    });
  }

  toLessonFromResource(resource: LessonDetailResource): Lesson {
    return new Lesson({
      id: resource.id,
      learningPathSlug: resource.learningPathSlug,
      learningPathTitle: resource.learningPathTitle,
      position: resource.position,
      number: resource.number,
      total: resource.total,
      title: resource.title,
      bodyHtml: resource.bodyHtml ?? '',
      completed: resource.completed,
      previousPosition: resource.previousPosition ?? null,
      nextPosition: resource.nextPosition ?? null,
    });
  }

  toLessonSummaryFromResource(resource: LessonSummaryResource): LessonSummary {
    return new LessonSummary({
      id: resource.id,
      learningPathSlug: resource.learningPathSlug,
      learningPathTitle: resource.learningPathTitle,
      position: resource.position,
      title: resource.title,
      completed: resource.completed,
    });
  }

  toKnowledgeTopics(resources: KnowledgeTopicResource[]): KnowledgeTopic[] {
    return resources.map(
      (resource, index) =>
        new KnowledgeTopic({
          id: index + 1,
          slug: resource.slug,
          label: resource.label,
          courses: resource.courses.map((course) => this.#toKnowledgeCourse(course)),
          lessonCount: resource.lessonCount,
          completedCount: resource.completedCount,
          percent: resource.percent,
        }),
    );
  }

  #toKnowledgeCourse(resource: KnowledgeCourseResource): KnowledgeCourse {
    return new KnowledgeCourse({
      id: resource.id,
      slug: resource.slug,
      title: resource.title,
      area: resource.area,
      lessonCount: resource.lessonCount,
      completedCount: resource.completedCount,
      percent: resource.percent,
    });
  }
}
