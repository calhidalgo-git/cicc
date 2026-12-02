import { BaseAssembler } from '../../shared/infrastructure/base-assembler';
import { Section } from '../domain/model/section.entity';
import { SectionPage } from '../domain/model/section-page.entity';
import { SectionPageResource, SectionResource, SectionsResponse } from './sections-response';

export class SectionAssembler implements BaseAssembler<Section, SectionResource, SectionsResponse> {
  toEntitiesFromResponse(response: SectionsResponse): Section[] {
    return response.sections.map((resource) => this.toEntityFromResource(resource));
  }

  toEntityFromResource(resource: SectionResource): Section {
    return new Section({
      id: resource.id,
      slug: resource.slug,
      label: resource.label,
      icon: resource.icon,
      group: resource.group,
      parent: resource.parent,
    });
  }

  toResourceFromEntity(entity: Section): SectionResource {
    return {
      id: entity.id,
      slug: entity.slug,
      label: entity.label,
      icon: entity.icon,
      group: entity.group,
      parent: entity.parent,
    } as SectionResource;
  }

  toSectionPageFromResource(resource: SectionPageResource): SectionPage {
    return new SectionPage({
      id: 0,
      slug: resource.slug,
      title: resource.title,
      introHtml: resource.introHtml,
      blocks: resource.blocks,
      empty: resource.empty,
    });
  }
}
