import { BaseAssembler } from '../../shared/infrastructure/base-assembler';
import { Dashboard } from '../domain/model/dashboard.entity';
import { DashboardResource, DashboardResponse } from './dashboard-response';

export class DashboardAssembler
  implements BaseAssembler<Dashboard, DashboardResource, DashboardResponse>
{
  toEntitiesFromResponse(response: DashboardResponse): Dashboard[] {
    return response.dashboards.map((resource) => this.toEntityFromResource(resource));
  }

  toEntityFromResource(resource: DashboardResource): Dashboard {
    return new Dashboard({
      id: resource.id ?? 0,
      resourceCount: resource.resourceCount,
      progressCount: resource.progressCount,
      assessmentCount: resource.assessmentCount,
      lessonCount: resource.lessonCount,
      areaNames: resource.areaNames,
      recommended: resource.recommended,
      paths: resource.paths,
      resources: resource.resources,
    });
  }

  toResourceFromEntity(entity: Dashboard): DashboardResource {
    return {
      id: entity.id,
      resourceCount: entity.resourceCount,
      progressCount: entity.progressCount,
      assessmentCount: entity.assessmentCount,
      lessonCount: entity.lessonCount,
      areaCount: entity.areaNames.length,
      areaNames: entity.areaNames,
      recommended: entity.recommended,
      paths: entity.paths,
      resources: entity.resources,
    } as DashboardResource;
  }
}
