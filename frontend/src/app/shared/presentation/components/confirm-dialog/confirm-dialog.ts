import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { TranslatePipe } from '@ngx-translate/core';

/** Translation keys of a confirmation dialog. It closes with true when confirmed. */
export interface ConfirmDialogData {
  title: string;
  message: string;
  confirm: string;
}

@Component({
  selector: 'app-confirm-dialog',
  imports: [MatButtonModule, MatDialogModule, TranslatePipe],
  template: `
    <h2 mat-dialog-title>{{ data.title | translate }}</h2>
    <div mat-dialog-content>{{ data.message | translate }}</div>
    <div mat-dialog-actions align="end">
      <button mat-button type="button" [mat-dialog-close]="false">{{ 'shell.cancel' | translate }}</button>
      <button mat-flat-button type="button" [mat-dialog-close]="true">{{ data.confirm | translate }}</button>
    </div>
  `,
})
export class ConfirmDialog {
  readonly data = inject<ConfirmDialogData>(MAT_DIALOG_DATA);
}
