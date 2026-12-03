import { Component, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { TranslatePipe } from '@ngx-translate/core';
import { AccountsStore } from '../../../application/accounts.store';
import { BaseForm } from '../../../../shared/presentation/components/base-form/base-form';

export const ROLE_NAMES = ['ROLE_PARTICIPANT', 'ROLE_EDITOR', 'ROLE_EVALUATOR', 'ROLE_ADMIN'] as const;

/** The password policy of the API: at least 8 characters, not only digits and not the username. */
export function passwordPolicy(usernameControl: string, passwordControl: string) {
  return (group: AbstractControl): ValidationErrors | null => {
    const username = String(group.get(usernameControl)?.value ?? '').trim().toLowerCase();
    const password = String(group.get(passwordControl)?.value ?? '');
    if (!password) return null;
    if (password.length < 8) return { passwordShort: true };
    if (/^\d+$/.test(password)) return { passwordDigits: true };
    if (username && password.toLowerCase() === username) return { passwordUsername: true };
    return null;
  };
}

@Component({
  selector: 'app-user-form',
  imports: [ReactiveFormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatSelectModule, TranslatePipe],
  templateUrl: './user-form.html',
  styleUrl: './user-form.css',
})
export class UserForm extends BaseForm {
  readonly store = inject(AccountsStore);
  readonly #dialogRef = inject(MatDialogRef<UserForm>);
  readonly roleNames = ROLE_NAMES;

  readonly form = inject(FormBuilder).nonNullable.group(
    {
      username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50), Validators.pattern(/^[\w.@+-]+$/)]],
      fullName: ['', [Validators.maxLength(150)]],
      password: ['', Validators.required],
      role: ['ROLE_PARTICIPANT', Validators.required],
    },
    { validators: passwordPolicy('username', 'password') },
  );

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
    this.store.createUser(
      { username: value.username.trim(), password: value.password, fullName: value.fullName.trim(), roles: [value.role] },
      () => this.#dialogRef.close(true),
    );
  }
}
