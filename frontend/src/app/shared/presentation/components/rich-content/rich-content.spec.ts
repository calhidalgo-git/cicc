import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateService } from '@ngx-translate/core';
import { Subject } from 'rxjs';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { IamStore } from '../../../../iam/application/iam.store';
import { RichContent } from './rich-content';

describe('RichContent', () => {
  let fixture: ComponentFixture<RichContent>;
  let http: HttpTestingController;
  let permission: ReturnType<typeof signal<boolean>>;
  let objectUrlNumber: number;
  const translationLabels: Record<string, string> = {
    'rich-content.secret-reveal': '🔒 Ver dato protegido',
    'rich-content.secret-forbidden': 'Sin permiso para ver este dato',
    'rich-content.secret-loading': 'Cargando dato protegido…',
    'rich-content.secret-retry': 'No se pudo revelar. Inténtalo de nuevo.',
    'rich-content.secret-copy': 'Copiar',
    'rich-content.secret-copied': 'Copiado',
    'rich-content.secret-copy-error': 'No se pudo copiar',
    'rich-content.image-unavailable': 'Imagen no disponible',
  };

  beforeEach(() => {
    permission = signal(false);
    objectUrlNumber = 0;
    TestBed.configureTestingModule({
      imports: [RichContent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: IamStore,
          useValue: {
            currentUser: signal(null),
            hasPermission: (name: string) =>
              name === 'view_secret' && permission(),
          },
        },
        {
          provide: TranslateService,
          useValue: {
            instant: (key: string) => translationLabels[key] ?? key,
            onLangChange: new Subject<void>(),
          },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(RichContent);
  });

  afterEach(() => {
    http.verify();
    vi.unstubAllGlobals();
  });

  it('keeps in-page links inside the lesson and scrolls to the heading', () => {
    const scrolled: string[] = [];
    const original = Element.prototype.scrollIntoView;
    // jsdom has no scrollIntoView: record which element the component scrolls to.
    Element.prototype.scrollIntoView = function (this: Element) {
      scrolled.push(this.textContent ?? '');
    };
    fixture.componentRef.setInput(
      'html',
      '<p><a href="#ejecución-del-paso-dos">b) Ejecución del paso dos</a></p><p>Texto</p><h3>Ejecución del paso DOS</h3>',
    );
    fixture.detectChanges();

    const link = fixture.nativeElement.querySelector('a') as HTMLAnchorElement;
    const click = new MouseEvent('click', { bubbles: true, cancelable: true });
    link.dispatchEvent(click);

    Element.prototype.scrollIntoView = original;
    expect(click.defaultPrevented).toBe(true);
    expect(scrolled).toEqual(['Ejecución del paso DOS']);
  });

  it('renders content with the rich-text styles', () => {
    fixture.componentRef.setInput('html', '<p>Contenido de prueba</p>');
    fixture.detectChanges();

    expect(
      fixture.nativeElement.querySelector('.rich-text.rich-content'),
    ).not.toBeNull();
  });

  it('keeps secrets blocked without permission, then reveals and copies them when permitted', async () => {
    fixture.componentRef.setInput('html', '<p>Dato ⟦secreto:7⟧</p>');
    fixture.detectChanges();

    const revealButton = fixture.nativeElement.querySelector(
      'button',
    ) as HTMLButtonElement;
    expect(revealButton.disabled).toBe(true);
    expect(revealButton.textContent).toBe('Sin permiso para ver este dato');
    http.expectNone('/api/v1/secrets/7/revelations');

    permission.set(true);
    fixture.detectChanges();
    expect(revealButton.disabled).toBe(false);
    revealButton.click();

    const request = http.expectOne('/api/v1/secrets/7/revelations');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({});
    request.flush({ value: 'valor confidencial' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('valor confidencial');
    const copyButton = fixture.nativeElement.querySelector(
      '.rich-content-copy-button',
    ) as HTMLButtonElement;
    expect(copyButton.textContent).toBe('Copiar');

    const originalClipboard = Object.getOwnPropertyDescriptor(
      window.navigator,
      'clipboard',
    );
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(window.navigator, 'clipboard', {
      configurable: true,
      value: { writeText },
    });
    try {
      copyButton.click();
      await Promise.resolve();

      expect(writeText).toHaveBeenCalledWith('valor confidencial');
      expect(copyButton.textContent).toBe('Copiado');
    } finally {
      if (originalClipboard) {
        Object.defineProperty(window.navigator, 'clipboard', originalClipboard);
      } else {
        Reflect.deleteProperty(window.navigator, 'clipboard');
      }
    }
  });

  it('locks a secret after the API rejects the reveal with 403', () => {
    permission.set(true);
    fixture.componentRef.setInput('html', '⟦secreto:8⟧');
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector(
      'button',
    ) as HTMLButtonElement;
    button.click();
    http
      .expectOne('/api/v1/secrets/8/revelations')
      .flush({ detail: 'Forbidden' }, { status: 403, statusText: 'Forbidden' });

    expect(button.disabled).toBe(true);
    expect(button.textContent).toBe('Sin permiso para ver este dato');
  });

  it('loads protected images with no more than four requests at a time and releases object URLs', () => {
    const createObjectURL = vi.fn(() => `blob:private-${objectUrlNumber++}`);
    const revokeObjectURL = vi.fn();
    vi.stubGlobal('URL', { createObjectURL, revokeObjectURL });
    const imageHtml = Array.from(
      { length: 5 },
      (_, index) => `<img src="/privado/${String(index).padStart(64, '0')}/">`,
    ).join('');
    fixture.componentRef.setInput('html', imageHtml);
    fixture.detectChanges();

    const firstBatch = http.match((request) =>
      request.url.startsWith('/api/v1/private-assets/'),
    );
    expect(firstBatch).toHaveLength(4);
    for (const request of firstBatch) {
      expect(request.request.responseType).toBe('blob');
      request.flush(new Blob(['image']));
    }

    const lastRequest = http.expectOne(
      `/api/v1/private-assets/${'4'.padStart(64, '0')}`,
    );
    lastRequest.flush(new Blob(['image']));
    expect(createObjectURL).toHaveBeenCalledTimes(5);

    fixture.destroy();
    expect(revokeObjectURL).toHaveBeenCalledTimes(5);
  });

  it('shows a translated fallback when a protected image cannot be loaded', () => {
    const hash = 'a'.repeat(64);
    fixture.componentRef.setInput(
      'html',
      `<img src="/privado/${hash}/" width="240" height="120">`,
    );
    fixture.detectChanges();

    http
      .expectOne(`/api/v1/private-assets/${hash}`)
      .flush(new Blob(['Not found']), { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    const placeholder = fixture.nativeElement.querySelector(
      '.rich-content-image-unavailable',
    ) as HTMLElement;
    expect(placeholder.textContent).toBe('Imagen no disponible');
    expect(placeholder.style.width).toBe('240px');
    expect(placeholder.style.height).toBe('120px');
  });
});
