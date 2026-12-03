import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { Assessment } from '../../../domain/model/assessment.entity';
import { AssessmentsStore } from '../../../application/assessments.store';
import { IamStore } from '../../../../iam/application/iam.store';
import { AssessmentForm } from '../../components/assessment-form/assessment-form';

@Component({
  selector: 'app-assessment-catalog',
  imports: [RouterLink, MatButtonModule, MatCardModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './assessment-catalog.html',
  styleUrl: './assessment-catalog.css',
})
export class AssessmentCatalog {
  readonly store = inject(AssessmentsStore);
  readonly iam = inject(IamStore);
  readonly #dialog = inject(MatDialog);

  constructor() {
    this.store.loadAssessments();
  }

  start(assessment: Assessment): void {
    this.store.startAttempt(assessment.id);
  }

  openForm(assessment: Assessment | null): void {
    this.#dialog.open(AssessmentForm, { data: assessment, autoFocus: 'first-tabbable' });
  }
}
