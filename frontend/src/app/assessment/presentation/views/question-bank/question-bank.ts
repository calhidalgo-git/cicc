import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { TranslatePipe } from '@ngx-translate/core';
import { IamStore } from '../../../../iam/application/iam.store';
import { AssessmentsStore } from '../../../application/assessments.store';
import { EvaluatorStore } from '../../../application/evaluator.store';
import { Question } from '../../../domain/model/question.entity';
import { QuestionForm, QuestionFormData } from '../../components/question-form/question-form';

@Component({
  selector: 'app-question-bank',
  imports: [
    MatButtonModule,
    MatFormFieldModule,
    MatPaginatorModule,
    MatProgressSpinnerModule,
    MatSelectModule,
    MatTableModule,
    TranslatePipe,
  ],
  templateUrl: './question-bank.html',
  styleUrl: './question-bank.css',
})
export class QuestionBank {
  readonly store = inject(EvaluatorStore);
  readonly assessments = inject(AssessmentsStore);
  readonly iam = inject(IamStore);
  readonly #dialog = inject(MatDialog);
  readonly columns = ['assessment', 'text', 'correct', 'actions'];
  readonly pageSize = 20;

  readonly assessmentFilter = signal<number | null>(null);
  readonly pageIndex = signal(0);
  readonly filtered = computed(() => {
    const id = this.assessmentFilter();
    const questions = this.store.questions();
    return id === null ? questions : questions.filter((question) => question.assessmentId === id);
  });
  readonly page = computed(() => {
    const start = this.pageIndex() * this.pageSize;
    return this.filtered().slice(start, start + this.pageSize);
  });

  constructor() {
    this.store.loadQuestions();
    this.assessments.loadAssessments();
  }

  filterBy(assessmentId: number | null): void {
    this.assessmentFilter.set(assessmentId);
    this.pageIndex.set(0);
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
  }

  openForm(question: Question | null): void {
    const data: QuestionFormData = {
      assessments: this.assessments.assessments(),
      question,
      assessmentId: this.assessmentFilter(),
    };
    this.#dialog.open(QuestionForm, { data, autoFocus: 'first-tabbable' });
  }

  importFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) this.store.importQuestions(file);
    input.value = '';
  }
}
