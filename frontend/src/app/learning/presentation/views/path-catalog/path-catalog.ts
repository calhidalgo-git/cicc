import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslatePipe } from '@ngx-translate/core';
import { AREAS, LearningStore } from '../../../application/learning.store';
import { LearningPath } from '../../../domain/model/learning-path.entity';

interface AreaGroup {
  area: string;
  paths: LearningPath[];
}

@Component({
  selector: 'app-path-catalog',
  imports: [
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    TranslatePipe,
  ],
  templateUrl: './path-catalog.html',
  styleUrl: './path-catalog.css',
})
export class PathCatalog implements OnInit {
  readonly store = inject(LearningStore);
  readonly areas = AREAS;
  readonly area = signal<string | null>(null);
  readonly query = signal('');

  readonly groups = computed<AreaGroup[]>(() => {
    const text = this.#normalize(this.query());
    const area = this.area();
    const visible = this.store
      .paths()
      .filter((path) => !area || path.area === area)
      .filter((path) => !text || this.#normalize(`${path.title} ${path.description}`).includes(text));
    const known = AREAS.filter((name) => visible.some((path) => path.area === name)).map((name) => ({
      area: name as string,
      paths: visible.filter((path) => path.area === name),
    }));
    const others = visible.filter((path) => !(AREAS as readonly string[]).includes(path.area));
    return others.length ? [...known, { area: 'learning.area.other', paths: others }] : known;
  });

  readonly visibleCount = computed(() => this.groups().reduce((sum, group) => sum + group.paths.length, 0));

  ngOnInit(): void {
    this.store.loadPaths();
  }

  setArea(area: string | null): void {
    this.area.set(this.area() === area ? null : area);
  }

  clear(): void {
    this.area.set(null);
    this.query.set('');
  }

  #normalize(text: string): string {
    return text
      .toLowerCase()
      .normalize('NFD')
      .replace(/[̀-ͯ]/g, '')
      .trim();
  }
}
