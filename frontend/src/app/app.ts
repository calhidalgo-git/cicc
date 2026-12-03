import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { SessionCleanup } from './shared/application/session-cleanup';

@Component({
  imports: [RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  constructor() {
    inject(SessionCleanup).watch();
  }
}
