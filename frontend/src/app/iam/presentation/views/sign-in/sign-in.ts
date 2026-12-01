import { Component, inject, OnInit } from '@angular/core';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { BaseForm } from '../../../../shared/presentation/components/base-form/base-form';
import { LanguageSwitcher } from '../../../../shared/presentation/components/language-switcher/language-switcher';
import { ThemeToggle } from '../../../../shared/presentation/components/theme-toggle/theme-toggle';
import { IamStore } from '../../../application/iam.store';

@Component({
  selector: 'app-sign-in',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    TranslatePipe,
    LanguageSwitcher,
    ThemeToggle,
  ],
  templateUrl: './sign-in.html',
  styleUrl: './sign-in.css',
})
export class SignIn extends BaseForm implements OnInit {
  readonly store = inject(IamStore);
  #fb = inject(FormBuilder);
  #route = inject(ActivatedRoute);
  expired = false;
  #returnUrl = '/dashboard';

  form = this.#fb.group({
    username: new FormControl<string>('', { nonNullable: true, validators: [Validators.required] }),
    password: new FormControl<string>('', { nonNullable: true, validators: [Validators.required] }),
  });

  constructor() {
    super();
  }

  ngOnInit(): void {
    const params = this.#route.snapshot.queryParamMap;
    this.expired = params.has('expired');
    this.#returnUrl = params.get('returnUrl') ?? '/dashboard';
    if (this.expired) {
      this.store.clearSession();
    }
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { username, password } = this.form.getRawValue();
    this.store.signIn(username.trim(), password, this.#returnUrl);
  }
}
