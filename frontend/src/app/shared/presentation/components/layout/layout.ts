import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatMenuModule } from '@angular/material/menu';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslatePipe } from '@ngx-translate/core';
import { LanguageSwitcher } from '../language-switcher/language-switcher';
import { ThemeToggle } from '../theme-toggle/theme-toggle';
import { IamStore } from '../../../../iam/application/iam.store';
import { ContentStore } from '../../../../content/application/content.store';
import { Section } from '../../../../content/domain/model/section.entity';

interface NavigationGroup {
  key: string;
  sections: Section[];
}

const GROUPS: Record<string, string> = {
  dashboard: 'start',
  search: 'start',
  library: 'learn',
  videos: 'learn',
  links: 'learn',
  paths: 'learn',
  lessons: 'learn',
  assessments: 'evaluate',
  results: 'evaluate',
  questions: 'evaluate',
  reports: 'manage',
  users: 'manage',
  roles: 'manage',
  settings: 'manage',
  audit: 'manage',
  backups: 'manage',
};

const GROUP_ORDER = ['start', 'learn', 'knowledge', 'evaluate', 'manage'];

@Component({
  selector: 'app-layout',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    FormsModule,
    MatButtonModule,
    MatMenuModule,
    MatTooltipModule,
    MatProgressBarModule,
    TranslatePipe,
    LanguageSwitcher,
    ThemeToggle,
  ],
  templateUrl: './layout.html',
  styleUrl: './layout.css',
})
export class Layout {
  readonly iamStore = inject(IamStore);
  readonly contentStore = inject(ContentStore);
  #router = inject(Router);
  readonly collapsed = signal(localStorage.getItem('cicc.sidebar') === 'collapsed');
  readonly mobileOpen = signal(false);
  query = '';

  readonly groups = computed<NavigationGroup[]>(() => {
    const grouped = new Map<string, Section[]>();
    for (const section of this.contentStore.sections()) {
      const key = GROUPS[section.slug] ?? 'knowledge';
      grouped.set(key, [...(grouped.get(key) ?? []), section]);
    }
    return GROUP_ORDER.filter((key) => grouped.has(key)).map((key) => ({
      key,
      sections: grouped.get(key)!,
    }));
  });

  toggleSidebar(): void {
    if (window.matchMedia('(max-width: 900px)').matches) {
      this.mobileOpen.update((open) => !open);
      return;
    }
    const collapsed = !this.collapsed();
    this.collapsed.set(collapsed);
    localStorage.setItem('cicc.sidebar', collapsed ? 'collapsed' : 'expanded');
  }

  closeMobile(): void {
    this.mobileOpen.set(false);
  }

  search(): void {
    const text = this.query.trim();
    if (!text) return;
    this.#router.navigate(['/search'], { queryParams: { q: text } }).then();
  }

  signOut(): void {
    this.contentStore.reset();
    this.iamStore.signOut();
  }
}
