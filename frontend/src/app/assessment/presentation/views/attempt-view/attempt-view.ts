import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatRadioModule } from '@angular/material/radio';
import { TranslatePipe } from '@ngx-translate/core';
import { interval } from 'rxjs';
import { AssessmentsStore } from '../../../application/assessments.store';
import { Attempt } from '../../../domain/model/attempt.entity';
import { SubmissionConfirmation } from '../../components/submission-confirmation/submission-confirmation';

@Component({
  selector: 'app-attempt-view',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatDialogModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    MatRadioModule,
    TranslatePipe,
  ],
  templateUrl: './attempt-view.html',
  styleUrl: './attempt-view.css',
})
export class AttemptView {
  readonly id = input.required<string>();
  readonly store = inject(AssessmentsStore);
  readonly #dialog = inject(MatDialog);
  readonly countdown = signal('--:--');
  readonly secondsRemaining = signal<number | null>(null);
  readonly correctCount = computed(() => this.store.attempt()?.results.filter((result) => result.right).length ?? 0);
  readonly unansweredCount = computed(
    () => this.store.attempt()?.results.filter((result) => result.chosen === null).length ?? 0,
  );
  readonly incorrectCount = computed(() => {
    const attempt = this.store.attempt();
    return attempt ? attempt.results.length - this.correctCount() - this.unansweredCount() : 0;
  });
  readonly progressPercent = computed(() => {
    const attempt = this.store.attempt();
    return attempt?.questions.length ? (this.store.answeredCount() / attempt.questions.length) * 100 : 0;
  });
  #autoSubmittedAttemptId: number | null = null;

  constructor() {
    effect(() => {
      const attemptId = Number(this.id());
      untracked(() => this.store.loadAttempt(attemptId));
    });
    interval(1000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.#updateCountdown());
  }

  answer(attempt: Attempt, questionId: number, optionIndex: number): void {
    if (this.store.attempt()?.id !== attempt.id) return;
    this.store.setAnswer(questionId, optionIndex);
  }

  confirmSubmission(): void {
    const dialog = this.#dialog.open(SubmissionConfirmation, {
      role: 'alertdialog',
      ariaLabel: 'Confirm assessment submission',
    });
    dialog.afterClosed().subscribe((confirmed: boolean | undefined) => {
      if (confirmed) this.store.submitAttempt();
    });
  }

  #updateCountdown(): void {
    const attempt = this.store.attempt();
    if (!attempt || attempt.finished) {
      this.secondsRemaining.set(null);
      this.countdown.set('--:--');
      return;
    }
    const deadline = Date.parse(attempt.deadline);
    if (!Number.isFinite(deadline)) return;
    const seconds = Math.max(0, Math.ceil((deadline - Date.now()) / 1000));
    this.secondsRemaining.set(seconds);
    this.countdown.set(this.#formatCountdown(seconds));
    if (seconds === 0 && this.#autoSubmittedAttemptId !== attempt.id) {
      this.#autoSubmittedAttemptId = attempt.id;
      this.store.submitAttempt(true);
    }
  }

  #formatCountdown(seconds: number): string {
    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);
    const remainder = seconds % 60;
    if (hours > 0) {
      return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}:${String(remainder).padStart(2, '0')}`;
    }
    return `${String(minutes).padStart(2, '0')}:${String(remainder).padStart(2, '0')}`;
  }
}
