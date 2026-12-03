import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { BackupsApi } from '../infrastructure/backups-api';
import { problemDetail, problemDetailFromBlob, saveBlob } from '../../shared/infrastructure/file-download';

export interface RestoredTable {
  table: string;
  rows: number;
}

@Injectable({
  providedIn: 'root',
})
export class BackupsStore {
  readonly #api = inject(BackupsApi);
  #sessionGeneration = 0;

  readonly #busySignal = signal<'export' | 'restore' | null>(null);
  readonly busy = this.#busySignal.asReadonly();
  readonly #errorSignal = signal<string | null>(null);
  /** The `detail` of the API (400 or 409), or a translation key. */
  readonly error = this.#errorSignal.asReadonly();
  readonly #restoredSignal = signal<RestoredTable[] | null>(null);
  readonly restored = this.#restoredSignal.asReadonly();

  exportBackup(): void {
    if (this.#busySignal() !== null) return;
    const generation = this.#sessionGeneration;
    this.#busySignal.set('export');
    this.#errorSignal.set(null);
    this.#api.exportBackup().subscribe({
      next: (blob) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        saveBlob(blob, 'cicc-content-backup.json');
      },
      error: async (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        this.#errorSignal.set((await problemDetailFromBlob(error)) ?? this.#formatError(error, 'backups.error.export'));
      },
    });
  }

  restore(file: File): void {
    if (this.#busySignal() !== null) return;
    const generation = this.#sessionGeneration;
    this.#busySignal.set('restore');
    this.#errorSignal.set(null);
    this.#restoredSignal.set(null);
    this.#api.restore(file).subscribe({
      next: (restored) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        this.#restoredSignal.set(Object.entries(restored).map(([table, rows]) => ({ table, rows })));
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        this.#errorSignal.set(problemDetail(error) ?? this.#formatError(error, 'backups.error.restore'));
      },
    });
  }

  reset(): void {
    this.#sessionGeneration += 1;
    this.#busySignal.set(null);
    this.#errorSignal.set(null);
    this.#restoredSignal.set(null);
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'backups.error.forbidden';
    if (error.status === 409) return 'backups.error.not-empty';
    return fallback;
  }
}
