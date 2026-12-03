import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { TranslatePipe } from '@ngx-translate/core';
import { Assessment } from '../../../domain/model/assessment.entity';
import { EvaluatorStore } from '../../../application/evaluator.store';
import { BaseForm } from '../../../../shared/presentation/components/base-form/base-form';

export const ASSESSMENT_AREAS = ['Mainframe', 'Distribuido', 'Transversal'] as const;

@Component({
  selector: 'app-assessment-form',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    TranslatePipe,
  ],
  templateUrl: './assessment-form.html',
  styleUrl: './assessment-form.css',
})
export class AssessmentForm extends BaseForm {
  readonly assessment = inject<Assessment | null>(MAT_DIALOG_DATA);
  readonly store = inject(EvaluatorStore);
  readonly #dialogRef = inject(MatDialogRef<AssessmentForm>);
  readonly areas = ASSESSMENT_AREAS;

  readonly form = inject(FormBuilder).nonNullable.group({
    title: [this.assessment?.title ?? '', [Validators.required, Validators.maxLength(200)]],
    area: [this.assessment?.area ?? 'Mainframe', Validators.required],
    minutes: [this.assessment?.minutes ?? 20, [Validators.required, Validators.min(1), Validators.max(240)]],
    passScore: [this.assessment?.passScore ?? 70, [Validators.required, Validators.min(0), Validators.max(100)]],
    maxAttempts: [this.assessment?.maxAttempts ?? 0, [Validators.required, Validators.min(0)]],
  });

  constructor() {
    super();
    this.store.clearFormError();
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.store.saveAssessment(
      this.assessment?.id ?? null,
      { ...value, title: value.title.trim() },
      () => this.#dialogRef.close(true),
    );
  }
}
