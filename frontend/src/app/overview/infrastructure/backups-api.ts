import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';

/** POST /api/v1/backups/restorations */
export interface RestorationResource {
  restored: Record<string, number>;
}

/** The JSON backup of the content: it has no passwords, protected data nor attachments. */
@Injectable({
  providedIn: 'root',
})
export class BackupsApi extends BaseApi {
  readonly #backups = `${environment.platformProviderApiBaseUrl}${environment.platformProviderBackupsEndpointPath}`;

  exportBackup(): Observable<Blob> {
    return this.http.post(this.#backups, null, { responseType: 'blob' });
  }

  /** Only works on a new installation: a 409 means the database already has progress or attempts. */
  restore(file: File): Observable<Record<string, number>> {
    const form = new FormData();
    form.append('file', file);
    return this.http
      .post<RestorationResource>(`${this.#backups}/restorations`, form)
      .pipe(map((resource) => resource.restored ?? {}));
  }
}
