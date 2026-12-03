import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AuditStore } from './audit.store';

describe('AuditStore', () => {
  let store: AuditStore;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    store = TestBed.inject(AuditStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('asks for the latest 100 records by default and for the chosen limit after', () => {
    store.load();
    http.expectOne('/api/v1/audit-records?limit=100').flush([
      { id: 1, username: null, action: 'Intento fallido de inicio de sesión: x', createdAt: '2026-12-03T15:04:05Z' },
    ]);
    expect(store.records()[0].username).toBe('');

    store.load(500);
    http.expectOne('/api/v1/audit-records?limit=500').flush([]);
    expect(store.limit()).toBe(500);
    expect(store.records()).toEqual([]);
  });

  it('keeps only the answer of the last request', () => {
    store.load(100);
    const first = http.expectOne('/api/v1/audit-records?limit=100');
    store.load(250);
    http.expectOne('/api/v1/audit-records?limit=250').flush([{ id: 2, username: 'ana', action: 'B', createdAt: '' }]);
    first.flush([{ id: 1, username: 'ana', action: 'A', createdAt: '' }]);

    expect(store.records().map((record) => record.action)).toEqual(['B']);
  });
});
