import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { Section } from '../domain/model/section.entity';
import { SectionPage } from '../domain/model/section-page.entity';
import { SectionAssembler } from './section-assembler';
import { SectionPageResource } from './sections-response';

@Injectable({
  providedIn: 'root',
})
export class ContentApi extends BaseApi {
  readonly #assembler = new SectionAssembler();
  readonly #baseUrl = environment.platformProviderApiBaseUrl;

  getSections(): Observable<Section[]> {
    return this.http
      .get<{ slug: string; label: string; icon: string }[]>(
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
}
