import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { AUDIT_LIMITS, AuditLimit, AuditStore } from '../../../application/audit.store';

/** The audit log, with the dates in Lima time whatever the browser's zone. */
@Component({
  selector: 'app-audit-log',
  imports: [MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressSpinnerModule, MatSelectModule, MatTableModule, TranslatePipe],
  templateUrl: './audit-log.html',
  styleUrl: './audit-log.css',
})
export class AuditLog {
  readonly store = inject(AuditStore);
  readonly #translate = inject(TranslateService);
  readonly limits = AUDIT_LIMITS;
  readonly columns = ['createdAt', 'username', 'action'];
  readonly query = signal('');

  readonly filtered = computed(() => {
    const query = this.query().trim().toLowerCase();
    const records = this.store.records();
    if (!query) return records;
    return records.filter(
      (record) => record.action.toLowerCase().includes(query) || record.username.toLowerCase().includes(query),
    );
  });

  constructor() {
    this.store.load();
  }

  changeLimit(limit: AuditLimit): void {
    this.store.load(limit);
  }

  updateQuery(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  limaTime(value: string): string {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return value;
    const locale = this.#translate.getCurrentLang() === 'en' ? 'en-US' : 'es-PE';
    return new Intl.DateTimeFormat(locale, {
      timeZone: 'America/Lima',
      dateStyle: 'medium',
      timeStyle: 'medium',
    }).format(date);
  }
}
