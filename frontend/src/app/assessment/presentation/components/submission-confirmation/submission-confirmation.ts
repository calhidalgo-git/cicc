import { Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule } from '@angular/material/dialog';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-submission-confirmation',
  imports: [MatButtonModule, MatDialogModule, TranslatePipe],
  template: `
    <h2 mat-dialog-title>{{ 'assessment.submit-dialog.title' | translate }}</h2>
    <div mat-dialog-content>{{ 'assessment.submit-dialog.message' | translate }}</div>
    <div mat-dialog-actions align="end">
      <button mat-button [mat-dialog-close]="false">{{ 'assessment.submit-dialog.cancel' | translate }}</button>
      <button mat-flat-button [mat-dialog-close]="true">{{ 'assessment.submit-dialog.confirm' | translate }}</button>
    </div>
  `,
})
export class SubmissionConfirmation {}
