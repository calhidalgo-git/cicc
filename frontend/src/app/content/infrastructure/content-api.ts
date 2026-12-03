import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { Section } from '../domain/model/section.entity';
import { SectionPage } from '../domain/model/section-page.entity';
import { SectionAssembler } from './section-assembler';
import { SectionPageResource, SectionResource } from './sections-response';

@Injectable({
  providedIn: 'root',
})
export class ContentApi extends BaseApi {
  readonly #assembler = new SectionAssembler();
  readonly #baseUrl = environment.platformProviderApiBaseUrl;

  getSections(): Observable<Section[]> {
    return this.http
      .get<Omit<SectionResource, 'id'>[]>(
        `${this.#baseUrl}${environment.platformProviderNavigationEndpointPath}`,
      )
      .pipe(
        map((resources) =>
          resources.map((resource, index) =>
            this.#assembler.toEntityFromResource({ id: index + 1, ...resource }),
          ),
        ),
      );
  }

  getSectionPage(slug: string): Observable<SectionPage> {
    return this.http
      .get<SectionPageResource>(
        `${this.#baseUrl}${environment.platformProviderSectionPagesEndpointPath}/${slug}`,
      )
      .pipe(map((resource) => this.#assembler.toSectionPageFromResource(resource)));
  }

  /** Saves the theory of a section: title, introduction and blocks, all as HTML the server sanitizes. */
  updateSectionPage(
    slug: string,
    body: { title: string; introHtml: string; blocks: { title: string; bodyHtml: string }[] },
  ): Observable<SectionPage> {
    return this.http
      .put<SectionPageResource>(
        `${this.#baseUrl}${environment.platformProviderSectionPagesEndpointPath}/${slug}`,
        body,
      )
      .pipe(map((resource) => this.#assembler.toSectionPageFromResource(resource)));
  }
}
