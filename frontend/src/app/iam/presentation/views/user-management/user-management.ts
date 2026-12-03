import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { TranslatePipe } from '@ngx-translate/core';
import { AccountsStore } from '../../../application/accounts.store';
import { IamStore } from '../../../application/iam.store';
import { UserAccount } from '../../../domain/model/user-account.entity';
import { UserForm } from '../../components/user-form/user-form';

@Component({
  selector: 'app-user-management',
  imports: [MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressSpinnerModule, MatTableModule, TranslatePipe],
  templateUrl: './user-management.html',
  styleUrl: './user-management.css',
})
export class UserManagement {
  readonly store = inject(AccountsStore);
  readonly iam = inject(IamStore);
  readonly #dialog = inject(MatDialog);
  readonly columns = ['username', 'fullName', 'roles', 'status', 'actions'];
  readonly query = signal('');
  readonly filtered = computed(() => {
    const query = this.query().trim().toLowerCase();
    if (!query) return this.store.users();
    return this.store
      .users()
      .filter((user) => user.username.toLowerCase().includes(query) || user.fullName.toLowerCase().includes(query));
  });

  constructor() {
    this.store.loadUsers();
  }

  updateQuery(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  isMe(user: UserAccount): boolean {
    return this.iam.currentUser()?.id === user.id;
  }

  openForm(): void {
    this.#dialog.open(UserForm, { autoFocus: 'first-tabbable' });
  }
}
