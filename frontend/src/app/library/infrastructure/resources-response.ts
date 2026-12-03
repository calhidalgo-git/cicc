import { BaseResource } from '../../shared/infrastructure/base-response';

export interface ResourceVersionResource extends BaseResource {
  id: number;
  number: number;
  notes: string | null;
  hasFile: boolean;
  fileName: string | null;
  createdAt: string;
}

export interface ResourceResource extends BaseResource {
  id: number;
  title: string;
  displayTitle: string;
  area: string;
  kind: string;
  displayKind: string;
  description: string;
  url: string | null;
  published: boolean;
  learningPathId: number | null;
  learningPathSlug: string | null;
  versionCount: number;
}

export interface ResourceDetailResource extends ResourceResource {
  versions: ResourceVersionResource[];
}
