import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { TranslatePipe } from '@ngx-translate/core';
import { BackupsStore } from '../../../application/backups.store';
import { ConfirmDialog, ConfirmDialogData } from '../../../../shared/presentation/components/confirm-dialog/confirm-dialog';

@Component({
  selector: 'app-backups',
  imports: [MatButtonModule, TranslatePipe],
  templateUrl: './backups.html',
  styleUrl: './backups.css',
})
export class Backups {
  readonly store = inject(BackupsStore);
  readonly #dialog = inject(MatDialog);

  restoreFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    const data: ConfirmDialogData = {
      title: 'backups.confirm.title',
      message: 'backups.confirm.message',
      confirm: 'backups.confirm.restore',
    };
    this.#dialog
      .open(ConfirmDialog, { data })
      .afterClosed()
      .subscribe((confirmed) => {
        if (confirmed) this.store.restore(file);
      });
  }
}
