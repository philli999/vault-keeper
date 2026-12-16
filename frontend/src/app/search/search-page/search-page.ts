import { Component, computed, inject, input } from '@angular/core';
import { NoteApi } from '../../notes/note-api';
import { noteUrl } from '../../notes/note-path-matcher';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatListModule } from '@angular/material/list';
import { splitSnippet } from '../snippet/snippet';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { VaultEvents } from '../../shared/vault-events';

@Component({
  imports: [MatProgressBarModule, MatListModule, RouterLink],
  selector: 'app-search-page',
  styleUrl: './search-page.scss',
  templateUrl: './search-page.html',
})
export class SearchPage {
  private api = inject(NoteApi);

  protected splitSnippet = splitSnippet;
  protected noteUrl = noteUrl;

  q = input<string>();
  tooShort = computed(() => (this.q() ?? '').trim().length < 2);
  hits = this.api.search(() => this.q() ?? '');

  constructor() {
  inject(VaultEvents).changes$.pipe(
    takeUntilDestroyed(),
  ).subscribe(() => this.hits.reload());
}
}
