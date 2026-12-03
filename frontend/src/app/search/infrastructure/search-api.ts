import { HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { SearchResults } from '../domain/model/search-results';

@Injectable({
  providedIn: 'root',
})
export class SearchApi extends BaseApi {
  readonly #endpoint = `${environment.platformProviderApiBaseUrl}/search`;

  search(query: string): Observable<SearchResults> {
    const params = new HttpParams().set('q', query);
    return this.http.get<SearchResults>(this.#endpoint, { params });
  }
}
