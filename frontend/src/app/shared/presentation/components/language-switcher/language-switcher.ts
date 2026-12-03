import { Component, inject } from '@angular/core';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';

@Component({
  selector: 'app-language-switcher',
  imports: [MatButtonToggleModule, TranslatePipe],
  templateUrl: './language-switcher.html',
  styleUrl: './language-switcher.css',
})
export class LanguageSwitcher {
  #translate = inject(TranslateService);
  protected currentLang = this.#translate.getCurrentLang() ?? 'es';
  protected languages = [...this.#translate.getLangs()];

  useLanguage(language: string) {
    this.#translate.use(language);
    this.currentLang = language;
    localStorage.setItem('cicc.lang', language);
    document.documentElement.lang = language;
  }
}
