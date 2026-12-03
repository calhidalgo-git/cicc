import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { SearchStore } from './search.store';

const results = {
  query: 'batch',
  resources: [
    {
      id: 8,
      title: 'Control de batch',
      displayTitle: 'Control de batch',
      area: 'Mainframe',
      displayKind: 'Guía',
      learningPathSlug: null,
    },
  ],
  lessons: [{ id: 4, title: 'Proceso batch', position: 2, learningPathSlug: 'bn-03', learningPathTitle: 'Batch' }],
  paths: [{ id: 3, slug: 'bn-03', title: 'Batch' }],
  theory: [{ slug: 'mainframe', title: 'Mainframe' }],
  assessments: [{ id: 1, title: 'Batch', area: 'Mainframe', questionCount: 6 }],
};

describe('SearchStore', () => {
  let store: SearchStore;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    store = TestBed.inject(SearchStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('sends a trimmed query and stores all result groups', () => {
    store.search('  batch  ');
    const request = http.expectOne(
      (candidate) => candidate.url === '/api/v1/search' && candidate.params.get('q') === 'batch',
    );
    expect(request.request.method).toBe('GET');
    request.flush(results);

    expect(store.query()).toBe('batch');
    expect(store.results()?.resources[0].displayTitle).toBe('Control de batch');
    expect(store.results()?.lessons[0].position).toBe(2);
    expect(store.results()?.assessments[0].questionCount).toBe(6);
    expect(store.loading()).toBe(false);
  });

  it('clears results without calling the API for a blank query', () => {
    store.search('   ');

    expect(store.query()).toBe('');
    expect(store.results()?.query).toBe('');
    expect(store.results()?.resources).toEqual([]);
    expect(store.loading()).toBe(false);
    expect(http.match('/api/v1/search')).toHaveLength(0);
  });

  it('ignores a pending response after the signed-in user changes', () => {
    store.search('batch');
    const pending = http.expectOne('/api/v1/search?q=batch');
    store.reset();
    pending.flush(results);

    expect(store.query()).toBe('');
    expect(store.results()).toBeNull();
    expect(store.loading()).toBe(false);
    expect(store.error()).toBeNull();
  });
});
