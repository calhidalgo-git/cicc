import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { ResourcesApi, ResourceFilters } from '../infrastructure/resources-api';
import { Resource } from '../domain/model/resource.entity';
import { ResourceVersion } from '../domain/model/resource-version.entity';

@Injectable({
  providedIn: 'root',
})
export class LibraryStore {
  readonly #resourcesApi = inject(ResourcesApi);
  #sessionGeneration = 0;
  #resourceRequestId = 0;
  #detailRequestId = 0;

  readonly #resourcesSignal = signal<Resource[]>([]);
  readonly resources = this.#resourcesSignal.asReadonly();
  readonly #loadingResourcesSignal = signal(false);
  readonly loadingResources = this.#loadingResourcesSignal.asReadonly();
  readonly #resourcesErrorSignal = signal<string | null>(null);
  readonly resourcesError = this.#resourcesErrorSignal.asReadonly();

  readonly #resourceSignal = signal<Resource | null>(null);
  readonly resource = this.#resourceSignal.asReadonly();
  readonly #loadingResourceSignal = signal(false);
  readonly loadingResource = this.#loadingResourceSignal.asReadonly();
  readonly #resourceErrorSignal = signal<string | null>(null);
  readonly resourceError = this.#resourceErrorSignal.asReadonly();

  readonly #downloadingVersionSignal = signal<number | null>(null);
  readonly downloadingVersion = this.#downloadingVersionSignal.asReadonly();
  readonly #downloadErrorSignal = signal<string | null>(null);
  readonly downloadError = this.#downloadErrorSignal.asReadonly();

  loadResources(filters: ResourceFilters): void {
    const generation = this.#sessionGeneration;
    const requestId = ++this.#resourceRequestId;
    this.#loadingResourcesSignal.set(true);
    this.#resourcesErrorSignal.set(null);
    this.#resourcesApi.getResources(filters).subscribe({
      next: (resources) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#resourceRequestId)) return;
        this.#resourcesSignal.set(resources);
        this.#loadingResourcesSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#resourceRequestId)) return;
        this.#resourcesErrorSignal.set(this.#formatError(error, 'library.error.load-resources'));
        this.#loadingResourcesSignal.set(false);
      },
    });
  }

  loadResource(id: number): void {
    if (!Number.isSafeInteger(id) || id < 1) {
      this.#resourceSignal.set(null);
      this.#resourceErrorSignal.set('library.error.not-found');
      this.#loadingResourceSignal.set(false);
      return;
    }

    const generation = this.#sessionGeneration;
    const requestId = ++this.#detailRequestId;
    this.#resourceSignal.set(null);
    this.#resourceErrorSignal.set(null);
    this.#loadingResourceSignal.set(true);
    this.#resourcesApi.getResource(id).subscribe({
      next: (resource) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#detailRequestId)) return;
        this.#resourceSignal.set(resource);
        this.#loadingResourceSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#detailRequestId)) return;
        this.#resourceErrorSignal.set(this.#formatError(error, 'library.error.load-resource'));
        this.#loadingResourceSignal.set(false);
      },
    });
  }

  download(version: ResourceVersion): void {
    if (this.#downloadingVersionSignal() !== null) return;
    const fileName = version.fileName;
    if (!version.hasFile || !fileName) {
      this.#downloadErrorSignal.set('library.error.no-file');
      return;
    }

    const generation = this.#sessionGeneration;
    this.#downloadErrorSignal.set(null);
    this.#downloadingVersionSignal.set(version.id);
    this.#resourcesApi.downloadVersion(version.id).subscribe({
      next: (blob) => {
        if (!this.#isCurrentSession(generation)) return;
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = fileName;
        link.style.display = 'none';
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.setTimeout(() => URL.revokeObjectURL(url), 0);
        this.#downloadingVersionSignal.set(null);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentSession(generation)) return;
        this.#downloadErrorSignal.set(this.#formatError(error, 'library.error.download'));
        this.#downloadingVersionSignal.set(null);
      },
    });
  }

  reset(): void {
    this.#sessionGeneration += 1;
    this.#resourceRequestId += 1;
    this.#detailRequestId += 1;
    this.#resourcesSignal.set([]);
    this.#loadingResourcesSignal.set(false);
    this.#resourcesErrorSignal.set(null);
    this.#resourceSignal.set(null);
    this.#loadingResourceSignal.set(false);
    this.#resourceErrorSignal.set(null);
    this.#downloadingVersionSignal.set(null);
    this.#downloadErrorSignal.set(null);
  }

  #isCurrentRequest(generation: number, requestId: number, currentRequestId: number): boolean {
    return this.#isCurrentSession(generation) && requestId === currentRequestId;
  }

  #isCurrentSession(generation: number): boolean {
    return generation === this.#sessionGeneration;
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'library.error.forbidden';
    if (error.status === 404) return 'library.error.not-found';
    return fallback;
  }
}
