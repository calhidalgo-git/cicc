import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { Dashboard } from '../domain/model/dashboard.entity';
import { DashboardAssembler } from './dashboard-assembler';
import { DashboardResource } from './dashboard-response';

@Injectable({
  providedIn: 'root',
})
export class OverviewApi extends BaseApi {
  readonly #assembler = new DashboardAssembler();

  getDashboard(): Observable<Dashboard> {
    return this.http
      .get<DashboardResource>(
        `${environment.platformProviderApiBaseUrl}${environment.platformProviderDashboardEndpointPath}`,
      )
      .pipe(map((resource) => this.#assembler.toEntityFromResource(resource)));
  }
}
