import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { LibraryStore } from './library.store';
import { ResourcesApi } from '../infrastructure/resources-api';

const resource = {
  id: 7,
  title: 'Recurso ficticio',
  displayTitle: 'Recurso ficticio',
  area: 'Mainframe',
  kind: 'Video',
  displayKind: 'Video',
  description: 'Descripción de prueba',
  url: null,
  published: false,
  learningPathId: null,
  learningPathSlug: null,
  versionCount: 1,
};

describe('LibraryStore', () => {
  let store: LibraryStore;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    store = TestBed.inject(LibraryStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads filtered resources and maps display fields', () => {
    store.loadResources({ q: 'guía', area: 'Mainframe', kind: 'Video', all: true });
    const request = http.expectOne(
      (candidate) =>
        candidate.url === '/api/v1/resources' &&
        candidate.params.get('q') === 'guía' &&
        candidate.params.get('area') === 'Mainframe' &&
        candidate.params.get('kind') === 'Video' &&
        candidate.params.get('all') === 'true',
    );
    expect(request.request.method).toBe('GET');
    request.flush([resource]);

    expect(store.resources().length).toBe(1);
    expect(store.resources()[0].displayTitle).toBe('Recurso ficticio');
    expect(store.resources()[0].published).toBe(false);
    expect(store.loadingResources()).toBe(false);
  });

  it('loads resource versions for the detail view', () => {
    store.loadResource(7);
    const request = http.expectOne('/api/v1/resources/7');
    expect(request.request.method).toBe('GET');
    request.flush({
      ...resource,
      versions: [
        {
          id: 12,
          number: 1,
          notes: 'Versión de ejemplo',
          hasFile: true,
          fileName: 'guia.pdf',
          createdAt: '2026-01-02T10:00:00Z',
        },
      ],
    });

    expect(store.resource()!.versions[0].fileName).toBe('guia.pdf');
    expect(store.resource()!.versions[0].hasFile).toBe(true);
    expect(store.loadingResource()).toBe(false);
  });

  it('downloads a version as a blob from its authenticated file endpoint', () => {
    const api = TestBed.inject(ResourcesApi);
    let downloaded: Blob | undefined;
    api.downloadVersion(12).subscribe((blob) => (downloaded = blob));
    const request = http.expectOne('/api/v1/resource-versions/12/file');
    expect(request.request.responseType).toBe('blob');
    request.flush(new Blob(['contenido ficticio']));
    expect(downloaded).toBeInstanceOf(Blob);
  });

  it('clears resource data and ignores responses from the previous session', () => {
    store.loadResources({ q: '', area: '', kind: null, all: true });
    const pending = http.expectOne(
      (request) => request.url === '/api/v1/resources' && request.params.get('all') === 'true',
    );
    store.reset();
    pending.flush([resource]);

    expect(store.resources()).toEqual([]);
    expect(store.loadingResources()).toBe(false);
    expect(store.resourcesError()).toBeNull();
  });
});
