import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { signal } from '@angular/core';
import { LearningStore } from '../../../application/learning.store';
import { MyLessons } from './my-lessons';

describe('MyLessons', () => {
  let fixture: ComponentFixture<MyLessons>;

  beforeEach(() => {
    const lessons = signal([
      {
        id: 12,
        learningPathSlug: 'ruta-a',
        learningPathTitle: 'Ruta A',
        position: 2,
        title: 'Lección A2',
        completed: true,
      },
      {
        id: 21,
        learningPathSlug: 'ruta-b',
        learningPathTitle: 'Ruta B',
        position: 1,
        title: 'Lección B1',
        completed: false,
      },
      {
        id: 11,
        learningPathSlug: 'ruta-a',
        learningPathTitle: 'Ruta A',
        position: 1,
        title: 'Lección A1',
        completed: false,
      },
    ]);

    TestBed.configureTestingModule({
      imports: [MyLessons],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        {
          provide: LearningStore,
          useValue: {
            myLessons: lessons.asReadonly(),
            myLessonsLoaded: signal(true),
            error: signal(null),
            loadMyLessons: vi.fn(),
          },
        },
      ],
    });
    fixture = TestBed.createComponent(MyLessons);
    fixture.detectChanges();
  });

  afterEach(() => TestBed.resetTestingModule());

  it('groups lessons by path, orders them and filters by completion', () => {
    const groups = () => [...fixture.nativeElement.querySelectorAll('.group')] as HTMLElement[];
    const links = () => [...fixture.nativeElement.querySelectorAll('.lesson')] as HTMLAnchorElement[];

    expect(groups().map((group) => group.querySelector('h2')?.textContent?.trim())).toEqual(['Ruta A', 'Ruta B']);
    expect(links().map((link) => link.getAttribute('href'))).toEqual([
      '/paths/ruta-a/lessons/1',
      '/paths/ruta-a/lessons/2',
      '/paths/ruta-b/lessons/1',
    ]);

    fixture.componentInstance.filter.set('pending');
    fixture.detectChanges();
    expect(links().map((link) => link.textContent?.trim())).toEqual(['1Lección A1', '1Lección B1']);

    fixture.componentInstance.filter.set('completed');
    fixture.detectChanges();
    expect(links().map((link) => link.textContent?.trim())).toEqual(['2Lección A2✓']);
  });
});
