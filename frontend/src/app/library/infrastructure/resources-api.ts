import { HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { Resource } from '../domain/model/resource.entity';
import { ResourcesAssembler } from './resources-assembler';
import { ResourceDetailResource, ResourceResource } from './resources-response';

export interface ResourceFilters {
  q: string;
  area: string;
  kind: string | null;
  all: boolean;
}

@Injectable({
  providedIn: 'root',
})
export class ResourcesApi extends BaseApi {
  readonly #assembler = new ResourcesAssembler();
  readonly #resources = `${environment.platformProviderApiBaseUrl}${environment.platformProviderResourcesEndpointPath}`;
  readonly #versions = `${environment.platformProviderApiBaseUrl}${environment.platformProviderResourceVersionsEndpointPath}`;

  getResources(filters: ResourceFilters): Observable<Resource[]> {
    let params = new HttpParams();
    if (filters.q) params = params.set('q', filters.q);
    if (filters.area) params = params.set('area', filters.area);
    if (filters.kind) params = params.set('kind', filters.kind);
    if (filters.all) params = params.set('all', 'true');
    return this.http
      .get<ResourceResource[]>(this.#resources, { params })
      .pipe(map((resources) => resources.map((resource) => this.#assembler.toResource(resource))));
  }

  getResource(id: number): Observable<Resource> {
    return this.http
      .get<ResourceDetailResource>(`${this.#resources}/${id}`)
      .pipe(map((resource) => this.#assembler.toResourceDetail(resource)));
  }

  downloadVersion(id: number): Observable<Blob> {
    return this.http.get(`${this.#versions}/${id}/file`, { responseType: 'blob' });
  }
}
