import { Component, inject } from '@angular/core';
import { FormArray, FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatRadioModule } from '@angular/material/radio';
import { MatSelectModule } from '@angular/material/select';
import { TranslatePipe } from '@ngx-translate/core';
import { Assessment } from '../../../domain/model/assessment.entity';
import { Question } from '../../../domain/model/question.entity';
import { EvaluatorStore } from '../../../application/evaluator.store';
import { BaseForm } from '../../../../shared/presentation/components/base-form/base-form';

export interface QuestionFormData {
  assessments: Assessment[];
  question: Question | null;
  assessmentId: number | null;
}

@Component({
  selector: 'app-question-form',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatRadioModule,
    MatSelectModule,
    TranslatePipe,
  ],
  templateUrl: './question-form.html',
  styleUrl: './question-form.css',
})
export class QuestionForm extends BaseForm {
  readonly data = inject<QuestionFormData>(MAT_DIALOG_DATA);
  readonly store = inject(EvaluatorStore);
  readonly #dialogRef = inject(MatDialogRef<QuestionForm>);
  readonly #fb = inject(FormBuilder);
  readonly editing = this.data.question !== null;

  readonly form = this.#fb.nonNullable.group({
    assessmentId: [
      { value: this.data.question?.assessmentId ?? this.data.assessmentId ?? 0, disabled: this.editing },
      [Validators.required, Validators.min(1)],
    ],
    text: [this.data.question?.text ?? '', [Validators.required, Validators.maxLength(2000)]],
    options: this.#fb.nonNullable.array(
      (this.data.question?.options ?? ['', '']).map((option) => this.#fb.nonNullable.control(option, Validators.required)),
    ),
    correct: [this.data.question?.correct ?? 0, Validators.required],
    explanation: [this.data.question?.explanation ?? ''],
  });

  constructor() {
    super();
    this.store.clearFormError();
  }

  get options(): FormArray<FormControl<string>> {
    return this.form.controls.options;
  }

  addOption(): void {
    this.options.push(this.#fb.nonNullable.control('', Validators.required));
  }

  removeOption(index: number): void {
    if (this.options.length <= 2) return;
    this.options.removeAt(index);
    const correct = this.form.controls.correct.value;
    if (correct === index) this.form.controls.correct.setValue(0);
    else if (correct > index) this.form.controls.correct.setValue(correct - 1);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.store.saveQuestion(
      value.assessmentId,
      this.data.question?.id ?? null,
      {
        text: value.text.trim(),
        options: value.options.map((option) => option.trim()),
        correct: value.correct,
        explanation: value.explanation.trim(),
      },
      () => this.#dialogRef.close(true),
    );
  }
}
