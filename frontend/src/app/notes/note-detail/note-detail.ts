import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { Router, RouterLink } from '@angular/router';
import { NoteApi } from '../note-api';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatChipsModule } from '@angular/material/chips';
import { MatListModule } from '@angular/material/list';
import { fieldLabel } from '../field-labels';
import { MatCardModule } from '@angular/material/card';
import { categoryLabel } from '../categories';
import { STAT_KEYS, StatBlock } from '../stat-block/stat-block';

@Component({
  imports: [MatProgressBarModule, MatChipsModule, MatListModule, MatCardModule, RouterLink, StatBlock],
  selector: 'app-note-detail',
  styleUrl: './note-detail.scss',
  templateUrl: './note-detail.html',
})
export class NoteDetail {
  private api = inject(NoteApi);
  private router = inject(Router);
  private title = inject(Title);

  protected categoryLabel = categoryLabel;

  path = input.required<string>();
  note = this.api.detail(this.path);

  notFound = computed(() =>
    (this.note.error() as HttpErrorResponse | undefined)?.status === 404);

  fields = computed(() =>
    Object.entries(this.note.hasValue() ? this.note.value().frontmatter : {})
      .filter(([key, value]) => !HIDDEN_KEYS.has(key) && !STAT_KEYS.has(key) && value != null && value !== '')
      .map(([key, value]) => ({ key, label: fieldLabel(key), value: formatValue(value) })),
  );

  constructor() {
    effect(() => {
      if (this.note.hasValue()) {
        this.title.setTitle(`${this.note.value().title} – Vault Keeper`);
      }
    });
  }

  onBodyClick(event: MouseEvent) {
    const anchor = (event.target as HTMLElement).closest('a');
    const href = anchor?.getAttribute('href');
    if (href?.startsWith('/notes/') && event.button === 0 && !event.ctrlKey && !event.metaKey) {
      event.preventDefault();
      this.router.navigateByUrl(href);
    }
  }
}

const WIKILINK = /\[\[([^\]|#]+)(?:#[^\]|]*)?(?:\|([^\]]+))?]]/g;

const HIDDEN_KEYS = new Set(['category', 'aliases', 'tags']);

function formatValue(value: unknown): string {
  if (Array.isArray(value)) {
    return value.map(formatValue).join(', ');
  }
  return String(value).replace(WIKILINK, (_, target, alias) => alias ?? target);
}
