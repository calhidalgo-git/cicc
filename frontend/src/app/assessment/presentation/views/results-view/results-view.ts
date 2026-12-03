import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { AssessmentsStore } from '../../../application/assessments.store';

@Component({
  selector: 'app-results-view',
  imports: [DatePipe, RouterLink, MatButtonModule, MatCardModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './results-view.html',
  styleUrl: './results-view.css',
})
export class ResultsView {
  readonly store = inject(AssessmentsStore);

  constructor() {
    this.store.loadResults();
  }
}
