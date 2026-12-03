import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { LearningStore } from '../../../application/learning.store';

@Component({
  selector: 'app-library',
  imports: [RouterLink, MatProgressBarModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './library.html',
  styleUrl: './library.css',
})
export class Library implements OnInit {
  readonly store = inject(LearningStore);

  ngOnInit(): void {
    this.store.loadTopics();
  }
}
