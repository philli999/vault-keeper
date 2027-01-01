import { Component, inject, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { NoteApi } from '../../notes/note-api';
import { noteUrl } from '../../notes/note-path-matcher';
import { NoteView } from '../../notes/note-view/note-view';

@Component({
  selector: 'app-note-preview',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatProgressBarModule, NoteView],
  templateUrl: './note-preview.html',
  styleUrl: './note-preview.scss',
})
export class NotePreview {
  path = input.required<string>();
  /** Ein Wikilink in der Vorschau: die verlinkte Notiz soll ebenfalls in der Vorschau erscheinen. */
  open = output<string>();
  closed = output<void>();

  protected noteUrl = noteUrl;
  note = inject(NoteApi).detail(this.path);

  openLink(href: string) {
    // "/notes/Orte/Dornbach" → "Orte/Dornbach.md", so wie die Pfade in den Zeilen
    this.open.emit(decodeURIComponent(href.slice('/notes/'.length)) + '.md');
  }
}
