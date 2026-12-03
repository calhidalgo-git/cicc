import { inject, Injectable, signal } from '@angular/core';
import { retry } from 'rxjs';
import { OverviewApi } from '../infrastructure/overview-api';
import { Dashboard } from '../domain/model/dashboard.entity';

@Injectable({
  providedIn: 'root',
})
export class OverviewStore {
  readonly #overviewApi = inject(OverviewApi);
  readonly #dashboardSignal = signal<Dashboard | null>(null);
  readonly dashboard = this.#dashboardSignal.asReadonly();
  readonly #loadingSignal = signal<boolean>(false);
  readonly loading = this.#loadingSignal.asReadonly();
  readonly #errorSignal = signal<string | null>(null);
  readonly error = this.#errorSignal.asReadonly();

  loadDashboard(): void {
    this.#loadingSignal.set(true);
    this.#errorSignal.set(null);
    this.#overviewApi
      .getDashboard()
      .pipe(retry(2))
      .subscribe({
        next: (dashboard) => {
          this.#dashboardSignal.set(dashboard);
          this.#loadingSignal.set(false);
        },
        error: () => {
          this.#errorSignal.set('overview.error.load-dashboard');
          this.#loadingSignal.set(false);
        },
      });
  }
}
