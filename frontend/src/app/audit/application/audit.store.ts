import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { AuditRecord } from '../domain/model/audit-record.entity';
import { AuditApi } from '../infrastructure/audit-api';

export const AUDIT_LIMITS = [100, 250, 500] as const;
export type AuditLimit = (typeof AUDIT_LIMITS)[number];

@Injectable({
  providedIn: 'root',
})
export class AuditStore {
  readonly #api = inject(AuditApi);
  #requestId = 0;

  readonly #recordsSignal = signal<AuditRecord[]>([]);
  readonly records = this.#recordsSignal.asReadonly();
  readonly #limitSignal = signal<AuditLimit>(100);
  readonly limit = this.#limitSignal.asReadonly();
  readonly #loadingSignal = signal(false);
  readonly loading = this.#loadingSignal.asReadonly();
  readonly #errorSignal = signal<string | null>(null);
  readonly error = this.#errorSignal.asReadonly();

  load(limit: AuditLimit = this.#limitSignal()): void {
    const requestId = ++this.#requestId;
    this.#limitSignal.set(limit);
    this.#loadingSignal.set(true);
    this.#errorSignal.set(null);
    this.#api.getRecords(limit).subscribe({
      next: (records) => {
        if (requestId !== this.#requestId) return;
        this.#recordsSignal.set(records);
        this.#loadingSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (requestId !== this.#requestId) return;
        this.#errorSignal.set(error.status === 403 ? 'audit.error.forbidden' : 'audit.error.load');
        this.#loadingSignal.set(false);
      },
    });
  }

  reset(): void {
    this.#requestId += 1;
    this.#recordsSignal.set([]);
    this.#limitSignal.set(100);
    this.#loadingSignal.set(false);
    this.#errorSignal.set(null);
  }
}
