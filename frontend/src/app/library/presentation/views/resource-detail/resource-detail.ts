import { Component, effect, inject, input, untracked } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { LibraryStore } from '../../../application/library.store';
import { ResourceVersion } from '../../../domain/model/resource-version.entity';

@Component({
  selector: 'app-resource-detail',
  imports: [DatePipe, RouterLink, MatButtonModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './resource-detail.html',
  styleUrl: './resource-detail.css',
})
export class ResourceDetail {
  readonly store = inject(LibraryStore);
  readonly id = input.required<string>();

  constructor() {
    effect(() => {
      const id = Number(this.id());
      untracked(() => this.store.loadResource(id));
    });
  }

  download(version: ResourceVersion): void {
    this.store.download(version);
  }
}
