import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { AccountsStore } from '../../../application/accounts.store';

/** The four roles and the permissions each one grants. Read only: roles change in the server. */
@Component({
  selector: 'app-role-list',
  imports: [MatButtonModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './role-list.html',
  styleUrl: './role-list.css',
})
export class RoleList {
  readonly store = inject(AccountsStore);

  constructor() {
    this.store.loadRoles();
  }
}
