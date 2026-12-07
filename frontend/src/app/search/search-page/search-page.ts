import { Component, computed, inject, input } from '@angular/core';
import { NoteApi } from '../../notes/note-api';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatListModule } from '@angular/material/list';
import { splitSnippet } from '../snippet/snippet';
import { RouterLink } from '@angular/router';

@Component({
  imports: [MatProgressBarModule, MatListModule, RouterLink],
  selector: 'app-search-page',
  styleUrl: './search-page.scss',
  templateUrl: './search-page.html',
})
export class SearchPage {
  private api = inject(NoteApi);

  protected splitSnippet = splitSnippet;

  q = input<string>();
  tooShort = computed(() => (this.q() ?? '').trim().length < 2);
  hits = this.api.search(() => this.q() ?? '');
}
