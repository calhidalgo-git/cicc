import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { Assessment } from '../../../domain/model/assessment.entity';
import { AssessmentsStore } from '../../../application/assessments.store';

@Component({
  selector: 'app-assessment-catalog',
  imports: [RouterLink, MatButtonModule, MatCardModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './assessment-catalog.html',
  styleUrl: './assessment-catalog.css',
})
export class AssessmentCatalog {
  readonly store = inject(AssessmentsStore);

  constructor() {
    this.store.loadAssessments();
  }

  start(assessment: Assessment): void {
    this.store.startAttempt(assessment.id);
  }
}
