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
import { LearningStore } from '../../../../learning/application/learning.store';
import { LibraryStore } from '../../../../library/application/library.store';
import { AssessmentsStore } from '../../../../assessment/application/assessments.store';
import { SearchStore } from '../../../../search/application/search.store';

interface NavigationEntry {
  section: Section;
  children: Section[];
}

interface NavigationGroup {
  key: string;
  entries: NavigationEntry[];
}

/** The API says the block of each entry and the entry it hangs from (the knowledge hangs from the library). */
const GROUP_ORDER = ['start', 'learn', 'evaluate', 'manage'];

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
  readonly learningStore = inject(LearningStore);
  readonly libraryStore = inject(LibraryStore);
  readonly assessmentsStore = inject(AssessmentsStore);
  readonly searchStore = inject(SearchStore);
  #router = inject(Router);
  readonly collapsed = signal(localStorage.getItem('cicc.sidebar') === 'collapsed');
  readonly mobileOpen = signal(false);
  readonly expanded = signal<Set<string>>(new Set(JSON.parse(localStorage.getItem('cicc.nav.expanded') ?? '[]')));
  query = '';

  readonly groups = computed<NavigationGroup[]>(() => {
    const sections = this.contentStore.sections();
    const slugs = new Set(sections.map((section) => section.slug));
    const grouped = new Map<string, NavigationEntry[]>();
    for (const section of sections) {
      if (section.parent && slugs.has(section.parent)) continue;
      const entry = { section, children: sections.filter((child) => child.parent === section.slug) };
      grouped.set(section.group, [...(grouped.get(section.group) ?? []), entry]);
    }
    return GROUP_ORDER.filter((key) => grouped.has(key)).map((key) => ({ key, entries: grouped.get(key)! }));
  });

  isExpanded(entry: NavigationEntry): boolean {
    const url = this.#router.url.split('?')[0];
    return this.expanded().has(entry.section.slug) || entry.children.some((child) => url === '/' + child.slug);
  }

  toggleChildren(slug: string, event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    const next = new Set(this.expanded());
    if (next.has(slug)) next.delete(slug);
    else next.add(slug);
    this.expanded.set(next);
    localStorage.setItem('cicc.nav.expanded', JSON.stringify([...next]));
  }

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
    this.learningStore.reset();
    this.libraryStore.reset();
    this.assessmentsStore.reset();
    this.searchStore.reset();
    this.iamStore.signOut();
  }
}
