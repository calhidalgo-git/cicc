import { BaseResource, BaseResponse } from '../../shared/infrastructure/base-response';
import { PathCard, RecommendedAssessment, ResourceCard } from '../domain/model/dashboard.entity';

export interface DashboardResponse extends BaseResponse {
  dashboards: DashboardResource[];
}

export interface DashboardResource extends BaseResource {
  id: number;
  resourceCount: number;
  progressCount: number;
  assessmentCount: number;
  lessonCount: number;
  areaCount: number;
  areaNames: string[];
  recommended: RecommendedAssessment | null;
  paths: PathCard[];
  resources: ResourceCard[];
}
