import { BaseResource, BaseResponse } from '../../shared/infrastructure/base-response';

/** GET /api/v1/learning-paths: the API answers with the list itself. */
export interface LearningPathsResponse extends BaseResponse {
  paths: LearningPathResource[];
}

export interface LearningPathResource extends BaseResource {
  id: number;
  slug: string;
  title: string;
  area: string;
  description: string;
  position: number;
  official: boolean;
  topic: string | null;
  lessonCount: number;
  completedCount: number;
  percent: number;
}

/** GET /api/v1/learning-paths/{slug} */
export interface LearningPathDetailResource extends BaseResource {
  id: number;
  slug: string;
  title: string;
  area: string;
  description: string;
  introHtml: string;
  official: boolean;
  topic: string | null;
  lessons: { id: number; position: number; title: string; completed: boolean }[];
  completedCount: number;
  percent: number;
}

/** GET /api/v1/learning-paths/{slug}/lessons/{position} */
export interface LessonDetailResource extends BaseResource {
  id: number;
  learningPathSlug: string;
  learningPathTitle: string;
  position: number;
  number: number;
  total: number;
  title: string;
  bodyHtml: string;
  body: string;
  completed: boolean;
  previousPosition: number | null;
  nextPosition: number | null;
}

/** GET /api/v1/lessons */
export interface LessonSummaryResource extends BaseResource {
  id: number;
  learningPathSlug: string;
  learningPathTitle: string;
  position: number;
  title: string;
  completed: boolean;
}

export interface KnowledgeCourseResource extends BaseResource {
  id: number;
  slug: string;
  title: string;
  area: string;
  lessonCount: number;
  completedCount: number;
  percent: number;
}

export interface KnowledgeTopicResource {
  slug: string;
  label: string;
  courses: KnowledgeCourseResource[];
  lessonCount: number;
  completedCount: number;
  percent: number;
}
