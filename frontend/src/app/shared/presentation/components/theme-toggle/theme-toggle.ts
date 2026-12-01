import { Component, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatTooltipModule } from '@angular/material/tooltip';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-theme-toggle',
  imports: [MatButtonModule, MatTooltipModule, TranslatePipe],
  templateUrl: './theme-toggle.html',
  styleUrl: './theme-toggle.css',
})
export class ThemeToggle {
  readonly dark = signal(document.documentElement.classList.contains('theme-dark'));

  toggle(): void {
    const dark = !this.dark();
    this.dark.set(dark);
    document.documentElement.classList.toggle('theme-dark', dark);
    localStorage.setItem('cicc.theme', dark ? 'dark' : 'light');
  }
}
