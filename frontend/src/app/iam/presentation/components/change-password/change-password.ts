import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { TranslatePipe } from '@ngx-translate/core';
import { AccountsStore } from '../../../application/accounts.store';
import { passwordPolicy } from '../user-form/user-form';

function sameNewPassword(group: AbstractControl): ValidationErrors | null {
  return group.get('newPassword')?.value === group.get('confirmation')?.value ? null : { mismatch: true };
}

/** Dialog of the user menu: changes the own password. Data: the username, for the policy. */
@Component({
  selector: 'app-change-password',
  imports: [ReactiveFormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule, TranslatePipe],
  templateUrl: './change-password.html',
  styleUrl: '../user-form/user-form.css',
})
export class ChangePassword {
  readonly store = inject(AccountsStore);
  readonly done = signal(false);

  readonly form = inject(FormBuilder).nonNullable.group(
    {
      username: [inject<string>(MAT_DIALOG_DATA)],
      currentPassword: ['', Validators.required],
      newPassword: ['', Validators.required],
      confirmation: ['', Validators.required],
    },
    { validators: [passwordPolicy('username', 'newPassword'), sameNewPassword] },
  );

  constructor() {
    this.store.clearFormError();
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.store.changePassword(value.currentPassword, value.newPassword, () => this.done.set(true));
  }
}
