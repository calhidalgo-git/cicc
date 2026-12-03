import { Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { AssessmentsStore } from '../../../application/assessments.store';
import { EvaluatorStore } from '../../../application/evaluator.store';

interface AssessmentSummaryRow {
  id: number;
  title: string;
  area: string;
  questionCount: number;
  attempts: number;
  bestScore: number | null;
  passScore: number;
}

/** Summary of what /assessments and /attempts already give, plus the Excel export of every attempt. */
@Component({
  selector: 'app-reports-view',
  imports: [MatButtonModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './reports-view.html',
  styleUrl: './reports-view.css',
})
export class ReportsView {
  readonly assessments = inject(AssessmentsStore);
  readonly evaluator = inject(EvaluatorStore);

  readonly loading = computed(() => this.assessments.loadingAssessments() || this.assessments.loadingResults());
  readonly error = computed(() => this.assessments.assessmentsError() ?? this.assessments.resultsError());

  readonly totals = computed(() => {
    const assessments = this.assessments.assessments();
    const results = this.assessments.results();
    const passed = results.filter((result) => result.passed).length;
    return {
      assessments: assessments.length,
      questions: assessments.reduce((total, item) => total + item.questionCount, 0),
      attempts: results.length,
      passRate: results.length === 0 ? 0 : Math.round((100 * passed) / results.length),
    };
  });

  readonly rows = computed<AssessmentSummaryRow[]>(() => {
    const results = this.assessments.results();
    return this.assessments.assessments().map((assessment) => {
      const own = results.filter((result) => result.assessmentId === assessment.id);
      const scores = own.map((result) => result.score).filter((score): score is number => typeof score === 'number');
      return {
        id: assessment.id,
        title: assessment.title,
        area: assessment.area,
        questionCount: assessment.questionCount,
        attempts: own.length,
        bestScore: scores.length === 0 ? null : Math.max(...scores),
        passScore: assessment.passScore,
      };
    });
  });

  constructor() {
    this.assessments.loadAssessments();
    this.assessments.loadResults();
  }

  retry(): void {
    this.assessments.loadAssessments();
    this.assessments.loadResults();
  }
}
