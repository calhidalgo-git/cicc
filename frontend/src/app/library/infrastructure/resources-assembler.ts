import { Resource } from '../domain/model/resource.entity';
import { ResourceVersion } from '../domain/model/resource-version.entity';
import { ResourceDetailResource, ResourceResource, ResourceVersionResource } from './resources-response';

export class ResourcesAssembler {
  toResource(resource: ResourceResource): Resource {
    return new Resource({
      id: resource.id,
      title: resource.title,
      displayTitle: resource.displayTitle,
      area: resource.area,
      kind: resource.kind,
      displayKind: resource.displayKind,
      description: resource.description,
      url: resource.url ?? null,
      published: resource.published,
      learningPathId: resource.learningPathId ?? null,
      learningPathSlug: resource.learningPathSlug ?? null,
      versionCount: resource.versionCount,
    });
  }

  toResourceDetail(resource: ResourceDetailResource): Resource {
    return new Resource({
      id: resource.id,
      title: resource.title,
      displayTitle: resource.displayTitle,
      area: resource.area,
      kind: resource.kind,
      displayKind: resource.displayKind,
      description: resource.description,
      url: resource.url ?? null,
      published: resource.published,
      learningPathId: resource.learningPathId ?? null,
      learningPathSlug: resource.learningPathSlug ?? null,
      versionCount: resource.versionCount,
      versions: resource.versions.map((version) => this.#toVersion(version)),
    });
  }

  #toVersion(resource: ResourceVersionResource): ResourceVersion {
    return new ResourceVersion({
      id: resource.id,
      number: resource.number,
      notes: resource.notes ?? null,
      hasFile: resource.hasFile,
      fileName: resource.fileName ?? null,
      createdAt: resource.createdAt,
    });
  }
}
