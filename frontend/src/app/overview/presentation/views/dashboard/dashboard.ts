import { Component, computed, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { OverviewStore } from '../../../application/overview.store';
import { IamStore } from '../../../../iam/application/iam.store';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, MatButtonModule, MatProgressBarModule, MatProgressSpinnerModule, TranslatePipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard implements OnInit {
  readonly store = inject(OverviewStore);
  readonly iamStore = inject(IamStore);
  readonly greeting = computed(() => {
    const hour = new Date().getHours();
    if (hour < 12) return 'overview.greeting.morning';
    if (hour < 19) return 'overview.greeting.afternoon';
    return 'overview.greeting.evening';
  });
  readonly recentResources = computed(() => this.store.dashboard()?.resources.slice(0, 5) ?? []);

  ngOnInit(): void {
    this.store.loadDashboard();
  }

  resourceLink(resource: { id: number; learningPathSlug: string | null }): string[] {
    return resource.learningPathSlug ? ['/paths'] : ['/library'];
  }
}
