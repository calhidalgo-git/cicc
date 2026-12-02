import { Component, computed, effect, inject, input } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { ContentStore } from '../../../application/content.store';
import { RichContent } from '../../../../shared/presentation/components/rich-content/rich-content';

@Component({
  selector: 'app-section-pending',
  imports: [RouterLink, MatButtonModule, MatProgressSpinnerModule, TranslatePipe, RichContent],
  templateUrl: './section-pending.html',
  styleUrl: './section-pending.css',
})
export class SectionPending {
  readonly store = inject(ContentStore);
  #title = inject(Title);
  readonly slug = input.required<string>();
  readonly section = computed(() => this.store.sections().find((s) => s.slug === this.slug()));

  constructor() {
    effect(() => {
      this.store.loadSectionPage(this.slug());
    });
    effect(() => {
      const label = this.section()?.label;
      if (label) this.#title.setTitle(`CICC · ${label}`);
    });
  }
}
