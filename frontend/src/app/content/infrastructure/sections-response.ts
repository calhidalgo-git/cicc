import { BaseResource, BaseResponse } from '../../shared/infrastructure/base-response';

export interface SectionsResponse extends BaseResponse {
  sections: SectionResource[];
}

export interface SectionResource extends BaseResource {
  id: number;
  slug: string;
  label: string;
  icon: string;
  group: string;
  parent: string | null;
}

export interface SectionPageResource {
  slug: string;
  title: string;
  introHtml: string;
  blocks: { title: string; bodyHtml: string }[];
  empty: boolean;
}
