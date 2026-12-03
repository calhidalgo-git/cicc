import { HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { AuditRecord } from '../domain/model/audit-record.entity';
import { AuditAssembler } from './audit-assembler';
import { AuditRecordResource } from './audit-response';

@Injectable({
  providedIn: 'root',
})
export class AuditApi extends BaseApi {
  readonly #assembler = new AuditAssembler();
  readonly #records = `${environment.platformProviderApiBaseUrl}${environment.platformProviderAuditRecordsEndpointPath}`;

  /** The latest records, newest first. The API accepts a limit from 1 to 500. */
  getRecords(limit: number): Observable<AuditRecord[]> {
    return this.http
      .get<AuditRecordResource[]>(this.#records, { params: new HttpParams().set('limit', limit) })
      .pipe(map((resources) => resources.map((resource) => this.#assembler.toAuditRecord(resource))));
  }
}
