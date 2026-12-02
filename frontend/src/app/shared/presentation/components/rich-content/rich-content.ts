import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  AfterViewChecked,
  Component,
  ElementRef,
  effect,
  inject,
  input,
  OnDestroy,
  ViewEncapsulation,
  viewChild,
} from '@angular/core';
import { EMPTY, Subscription, catchError, from, mergeMap, tap } from 'rxjs';
import { TranslateService } from '@ngx-translate/core';
import { environment } from '../../../../../environments/environment';
import { IamStore } from '../../../../iam/application/iam.store';

interface SecretRevealResponse {
  value: string;
}

@Component({
  selector: 'app-rich-content',
  standalone: true,
  encapsulation: ViewEncapsulation.None,
  templateUrl: './rich-content.html',
  styleUrl: './rich-content.css',
})
export class RichContent implements AfterViewChecked, OnDestroy {
  readonly html = input('');
  readonly contentRef = viewChild.required<ElementRef<HTMLElement>>('content');
  readonly #http = inject(HttpClient);
  readonly #iamStore = inject(IamStore);
  readonly #translate = inject(TranslateService);
  readonly #secretButtons = new Set<HTMLButtonElement>();
  readonly #copyButtons = new Set<HTMLButtonElement>();
  readonly #imagePlaceholders = new Set<HTMLElement>();
  readonly #secretValues = new Map<HTMLButtonElement, string>();
  readonly #secretSubscriptions = new Set<Subscription>();
  readonly #objectUrls = new Set<string>();
  #lastHtml: string | null = null;
  #imageSubscription?: Subscription;
  #translationSubscription?: Subscription;

  constructor() {
    effect(() => {
      this.#iamStore.currentUser();
      this.#updateSecretPermissions();
    });
    this.#translationSubscription = this.#translate.onLangChange.subscribe(
      () => {
        this.#updateButtonLabels();
      },
    );
  }

  ngAfterViewChecked(): void {
    const html = this.html();
    if (html === this.#lastHtml) {
      return;
    }

    this.#lastHtml = html;
    this.#imageSubscription?.unsubscribe();
    this.#cancelSecretSubscriptions();
    this.#revokeObjectUrls();
    this.#secretButtons.clear();
    this.#copyButtons.clear();
    this.#imagePlaceholders.clear();
    this.#secretValues.clear();

    const content = this.contentRef().nativeElement;
    this.#replaceSecretMarkers(content);
    this.#updateSecretPermissions();
    this.#loadPrivateImages(content);
  }

  ngOnDestroy(): void {
    this.#imageSubscription?.unsubscribe();
    this.#cancelSecretSubscriptions();
    this.#translationSubscription?.unsubscribe();
    this.#revokeObjectUrls();
    this.#secretButtons.clear();
    this.#copyButtons.clear();
    this.#imagePlaceholders.clear();
    this.#secretValues.clear();
  }

  onContentClick(event: Event): void {
    const target = event.target;
    if (!(target instanceof Element)) {
      return;
    }

    const anchor = target.closest<HTMLAnchorElement>('a[href^="#"]');
    if (anchor && this.contentRef().nativeElement.contains(anchor)) {
      // In-page links of the imported documents. With <base href="/"> the browser would leave
      // the page, and the sanitizer removes the ids, so the heading is found by its text.
      event.preventDefault();
      this.#scrollToAnchor(anchor);
      return;
    }

    const button = target.closest<HTMLButtonElement>(
      'button[data-secret-id], button[data-copy-secret]',
    );
    if (!button || !this.contentRef().nativeElement.contains(button)) {
      return;
    }

    if (button.dataset['secretId']) {
      this.#revealSecret(button);
      return;
    }

    this.#copySecret(button);
  }

  #scrollToAnchor(anchor: HTMLAnchorElement): void {
    const content = this.contentRef().nativeElement;
    let wanted = '';
    try {
      wanted = decodeURIComponent((anchor.getAttribute('href') ?? '').slice(1));
    } catch {
      wanted = (anchor.getAttribute('href') ?? '').slice(1);
    }
    const linkText = RichContent.slugify(anchor.textContent ?? '');
    const candidates = [
      ...content.querySelectorAll<HTMLElement>('[id], h2, h3, h4, p > strong:only-child'),
    ].filter((element) => element !== anchor && !anchor.contains(element));
    const target =
      candidates.find((element) => element.id === wanted) ??
      candidates.find((element) => RichContent.slugify(element.textContent ?? '') === wanted) ??
      candidates.find((element) => {
        const slug = RichContent.slugify(element.textContent ?? '');
        return slug !== '' && (slug === linkText || linkText.endsWith(slug));
      });
    target?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  /**
   * The identifier pandoc gives a heading: lowercase, punctuation removed, spaces as hyphens and
   * nothing before the first letter.
   */
  static slugify(text: string): string {
    return text
      .toLowerCase()
      .replace(/[^\p{L}\p{N}\s_.-]/gu, '')
      .trim()
      .replace(/\s+/g, '-')
      .replace(/^[^\p{L}]+/u, '');
  }

  #replaceSecretMarkers(content: HTMLElement): void {
    const document = content.ownerDocument;
    const textFilter = document.defaultView?.NodeFilter.SHOW_TEXT ?? 4;
    const walker = document.createTreeWalker(content, textFilter);
    const textNodes: Text[] = [];
    let node = walker.nextNode();

    while (node) {
      if (
        node.parentElement &&
        !node.parentElement.closest('button, script, style')
      ) {
        textNodes.push(node as Text);
      }
      node = walker.nextNode();
    }

    for (const textNode of textNodes) {
      const text = textNode.textContent ?? '';
      const matches = [...text.matchAll(/⟦secreto:(\d+)⟧/g)];
      if (matches.length === 0) {
        continue;
      }

      const fragment = document.createDocumentFragment();
      let offset = 0;
      for (const match of matches) {
        const index = match.index ?? 0;
        fragment.append(document.createTextNode(text.slice(offset, index)));
        fragment.append(this.#createSecretButton(match[1]));
        offset = index + match[0].length;
      }
      fragment.append(document.createTextNode(text.slice(offset)));
      textNode.replaceWith(fragment);
    }
  }

  #createSecretButton(secretId: string): HTMLButtonElement {
    const button =
      this.contentRef().nativeElement.ownerDocument.createElement('button');
    button.type = 'button';
    button.className = 'rich-content-secret-button';
    button.dataset['secretId'] = secretId;
    button.dataset['state'] = 'blocked';
    this.#secretButtons.add(button);
    this.#setSecretButtonLabel(button);
    return button;
  }

  #updateSecretPermissions(): void {
    const permitted = this.#iamStore.hasPermission('view_secret');
    for (const button of this.#secretButtons) {
      const state = button.dataset['state'];
      if (state !== 'loading' && state !== 'forbidden') {
        if (!permitted && state !== 'blocked') {
          button.dataset['state'] = 'blocked';
        } else if (permitted && state === 'blocked') {
          button.dataset['state'] = 'idle';
        }
      }
      this.#setSecretButtonLabel(button);
    }
    for (const placeholder of this.#imagePlaceholders) {
      this.#setImagePlaceholderLabel(placeholder);
    }
  }

  #setSecretButtonLabel(button: HTMLButtonElement): void {
    const state = button.dataset['state'];
    const labels: Record<string, string> = {
      idle: 'secret-reveal',
      blocked: 'secret-forbidden',
      forbidden: 'secret-forbidden',
      loading: 'secret-loading',
      error: 'secret-retry',
    };
    button.textContent = this.#text(labels[state ?? 'blocked']);
    button.disabled =
      state === 'blocked' || state === 'forbidden' || state === 'loading';
  }

  #revealSecret(button: HTMLButtonElement): void {
    if (
      button.dataset['state'] !== 'idle' &&
      button.dataset['state'] !== 'error'
    ) {
      return;
    }
    if (!this.#iamStore.hasPermission('view_secret')) {
      button.dataset['state'] = 'blocked';
      this.#setSecretButtonLabel(button);
      return;
    }

    button.dataset['state'] = 'loading';
    this.#setSecretButtonLabel(button);
    const url =
      `${environment.platformProviderApiBaseUrl}` +
      `${environment.platformProviderSecretRevelationsEndpointPath}/` +
      `${button.dataset['secretId']}/revelations`;

    let subscription: Subscription;
    subscription = this.#http.post<SecretRevealResponse>(url, {}).subscribe({
      next: (response) => {
        if (typeof response?.value !== 'string') {
          button.dataset['state'] = 'error';
          this.#setSecretButtonLabel(button);
          return;
        }
        this.#showSecretValue(button, response.value);
      },
      error: (error: HttpErrorResponse) => {
        if (error.status === 403) {
          button.dataset['state'] = 'forbidden';
        } else {
          button.dataset['state'] = 'error';
        }
        this.#setSecretButtonLabel(button);
        this.#secretSubscriptions.delete(subscription);
      },
      complete: () => this.#secretSubscriptions.delete(subscription),
    });
    this.#secretSubscriptions.add(subscription);
  }

  #showSecretValue(secretButton: HTMLButtonElement, value: string): void {
    const document = secretButton.ownerDocument;
    const valueElement = document.createElement('span');
    valueElement.className = 'rich-content-secret-value';
    valueElement.textContent = value;

    const copyButton = document.createElement('button');
    copyButton.type = 'button';
    copyButton.className = 'rich-content-copy-button';
    copyButton.dataset['copySecret'] = 'true';
    copyButton.dataset['copyState'] = 'ready';
    this.#copyButtons.add(copyButton);
    this.#secretValues.set(copyButton, value);
    this.#setCopyButtonLabel(copyButton);

    secretButton.replaceWith(valueElement, copyButton);
    this.#secretButtons.delete(secretButton);
  }

  #copySecret(button: HTMLButtonElement): void {
    const value = this.#secretValues.get(button);
    if (value === undefined) {
      return;
    }
    const clipboard = button.ownerDocument.defaultView?.navigator.clipboard;
    if (!clipboard?.writeText) {
      button.dataset['copyState'] = 'error';
      this.#setCopyButtonLabel(button);
      return;
    }

    void clipboard.writeText(value).then(
      () => {
        button.dataset['copyState'] = 'copied';
        this.#setCopyButtonLabel(button);
      },
      () => {
        button.dataset['copyState'] = 'error';
        this.#setCopyButtonLabel(button);
      },
    );
  }

  #setCopyButtonLabel(button: HTMLButtonElement): void {
    const labels: Record<string, string> = {
      ready: 'secret-copy',
      copied: 'secret-copied',
      error: 'secret-copy-error',
    };
    button.textContent = this.#text(
      labels[button.dataset['copyState'] ?? 'ready'],
    );
  }

  #updateButtonLabels(): void {
    this.#updateSecretPermissions();
    for (const button of this.#copyButtons) {
      this.#setCopyButtonLabel(button);
    }
  }

  #loadPrivateImages(content: HTMLElement): void {
    const images = [
      ...content.querySelectorAll<HTMLImageElement>('img[src^="/privado/"]'),
    ];
    const requests: { image: HTMLImageElement; key: string }[] = [];

    for (const image of images) {
      image.classList.add('rich-content-image-loading');
      image.setAttribute('aria-busy', 'true');
      const match = image
        .getAttribute('src')
        ?.match(/^\/privado\/([0-9a-f]{64})\/?$/);
      if (!match) {
        this.#showImageUnavailable(image);
        continue;
      }
      requests.push({ image, key: match[1] });
    }

    this.#imageSubscription = from(requests)
      .pipe(
        mergeMap(
          ({ image, key }) =>
            this.#http
              .get(
                `${environment.platformProviderApiBaseUrl}` +
                  `${environment.platformProviderPrivateAssetsEndpointPath}/${key}`,
                { responseType: 'blob' },
              )
              .pipe(
                tap((blob) => this.#showPrivateImage(image, blob)),
                catchError(() => {
                  this.#showImageUnavailable(image);
                  return EMPTY;
                }),
              ),
          4,
        ),
      )
      .subscribe();
  }

  #showPrivateImage(image: HTMLImageElement, blob: Blob): void {
    if (!image.isConnected) {
      return;
    }

    const objectUrl = URL.createObjectURL(blob);
    this.#objectUrls.add(objectUrl);
    image.addEventListener(
      'load',
      () => {
        image.classList.remove('rich-content-image-loading');
        image.removeAttribute('aria-busy');
      },
      { once: true },
    );
    image.addEventListener(
      'error',
      () => {
        URL.revokeObjectURL(objectUrl);
        this.#objectUrls.delete(objectUrl);
        this.#showImageUnavailable(image);
      },
      { once: true },
    );
    image.src = objectUrl;
  }

  #showImageUnavailable(image: HTMLImageElement): void {
    if (!image.isConnected) {
      return;
    }

    const placeholder = image.ownerDocument.createElement('span');
    placeholder.className = 'rich-content-image-unavailable';
    placeholder.setAttribute('role', 'img');
    this.#copyImageDimensions(image, placeholder);
    this.#imagePlaceholders.add(placeholder);
    this.#setImagePlaceholderLabel(placeholder);
    image.replaceWith(placeholder);
  }

  #setImagePlaceholderLabel(placeholder: HTMLElement): void {
    const label = this.#text('image-unavailable');
    placeholder.setAttribute('aria-label', label);
    placeholder.textContent = label;
  }

  #copyImageDimensions(
    image: HTMLImageElement,
    placeholder: HTMLElement,
  ): void {
    for (const dimension of ['width', 'height']) {
      const value = image.getAttribute(dimension);
      if (value && /^\d+$/.test(value)) {
        placeholder.style.setProperty(dimension, `${value}px`);
      }
    }
  }

  #revokeObjectUrls(): void {
    for (const objectUrl of this.#objectUrls) {
      URL.revokeObjectURL(objectUrl);
    }
    this.#objectUrls.clear();
  }

  #cancelSecretSubscriptions(): void {
    for (const subscription of this.#secretSubscriptions) {
      subscription.unsubscribe();
    }
    this.#secretSubscriptions.clear();
  }

  #text(key: string): string {
    return this.#translate.instant(`rich-content.${key}`);
  }
}
