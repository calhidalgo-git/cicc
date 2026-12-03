import { Component, computed, inject, input } from '@angular/core';
import { Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-page-not-found',
  imports: [MatButtonModule, TranslatePipe],
  templateUrl: './page-not-found.html',
  styleUrl: './page-not-found.css',
})
export class PageNotFound {
  #router = inject(Router);
  /** Route data: the same page says «no permission» for the routes a permission guard closes. */
  readonly forbidden = input(false);
  readonly prefix = computed(() => (this.forbidden() ? 'page-not-found.forbidden' : 'page-not-found'));

  protected navigateToDashboard() {
    this.#router.navigate(['/dashboard']).then();
  }
}
