import { effect, inject, Injectable, Injector, untracked } from '@angular/core';
import { IamStore } from '../../iam/application/iam.store';
import { AccountsStore } from '../../iam/application/accounts.store';
import { ContentStore } from '../../content/application/content.store';
import { LearningStore } from '../../learning/application/learning.store';
import { LibraryStore } from '../../library/application/library.store';
import { AssessmentsStore } from '../../assessment/application/assessments.store';
import { EvaluatorStore } from '../../assessment/application/evaluator.store';
import { SearchStore } from '../../search/application/search.store';
import { AuditStore } from '../../audit/application/audit.store';
import { BackupsStore } from '../../overview/application/backups.store';

/**
 * Forgets the data of a session when the person changes: on «Sign out», when the token expires
 * (401) and when someone else signs in in the same tab. The stores are fetched lazily so that
 * none is created, and none calls the API, before there is a session.
 */
@Injectable({
  providedIn: 'root',
})
export class SessionCleanup {
  readonly #injector = inject(Injector);
  readonly #iam = inject(IamStore);
  #previousUser: string | null | undefined = undefined;

  /** Starts watching the signed-in user. Called once by the root component. */
  watch(): void {
    effect(
      () => {
        const current = this.#iam.currentUser()?.username ?? null;
        untracked(() => this.#onUserChange(current));
      },
      { injector: this.#injector },
    );
  }

  clear(): void {
    for (const store of [
      ContentStore,
      LearningStore,
      LibraryStore,
      AssessmentsStore,
      EvaluatorStore,
      SearchStore,
      AccountsStore,
      AuditStore,
      BackupsStore,
    ]) {
      this.#injector.get<{ reset(): void }>(store).reset();
    }
  }

  #onUserChange(current: string | null): void {
    const previous = this.#previousUser;
    this.#previousUser = current;
    if (previous === undefined || previous === current) return;
    if (previous !== null) this.clear();
    if (current !== null && previous !== null) this.#injector.get(ContentStore).reload();
    else if (current !== null) {
      const content = this.#injector.get(ContentStore);
      if (content.sections().length === 0 && !content.loading()) content.reload();
    }
  }
}
