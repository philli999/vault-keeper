import { Component, inject, input } from '@angular/core';
import { NoteApi } from '../note-api';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatListModule } from '@angular/material/list';
import { RouterLink } from '@angular/router';
import { MatChipsModule } from '@angular/material/chips';
import { CATEGORIES, categoryLabel } from '../categories';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { categoryIcon } from '../categories';
import { noteUrl } from '../note-path-matcher';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { VaultEvents } from '../../shared/vault-events';

@Component({
  imports: [MatListModule, MatProgressBarModule, RouterLink, MatChipsModule, MatCardModule, MatIconModule],
  selector: 'app-note-list',
  styleUrl: './note-list.scss',
  templateUrl: './note-list.html',
})
export class NoteList {
  private api = inject(NoteApi);

  protected categories = CATEGORIES;
  protected categoryLabel = categoryLabel;
  protected categoryIcon = categoryIcon;
  protected noteUrl = noteUrl;


  category = input<string>();
  tag = input<string>();

  notes = this.api.list(this.category, this.tag);

  constructor() {
  inject(VaultEvents).changes$.pipe(
    takeUntilDestroyed(),
  ).subscribe(() => this.notes.reload());
}
}
