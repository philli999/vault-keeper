import { HttpErrorResponse } from '@angular/common/http';
import { afterNextRender, Component, computed, effect, inject, Injector, input } from '@angular/core';
import { DomSanitizer, Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NoteApi } from '../note-api';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatChipsModule } from '@angular/material/chips';
import { MatListModule } from '@angular/material/list';
import { fieldLabel } from '../field-labels';
import { valueLabel } from '../value-labels';
import { MatCardModule } from '@angular/material/card';
import { categoryLabel } from '../categories';
import { STAT_KEYS, StatBlock } from '../stat-block/stat-block';
import { LinkView } from '../note.model';
import { noteUrl } from '../note-path-matcher';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { VaultEvents } from '../../shared/vault-events';
import { MatSnackBar } from '@angular/material/snack-bar';
import { IssueLine } from '../../issues/issue-line/issue-line';

@Component({
  imports: [MatProgressBarModule, MatChipsModule, MatListModule, MatCardModule, RouterLink, StatBlock, IssueLine],
  selector: 'app-note-detail',
  styleUrl: './note-detail.scss',
  templateUrl: './note-detail.html',
})
export class NoteDetail {
  private api = inject(NoteApi);
  private router = inject(Router);
  private title = inject(Title);
  private snackBar = inject(MatSnackBar);
  private injector = inject(Injector);
  private fragment = toSignal(inject(ActivatedRoute).fragment, { initialValue: null });
  private reloadPending = false;

  protected categoryLabel = categoryLabel;
  protected noteUrl = noteUrl;

  path = input.required<string>();
  note = this.api.detail(this.path);

  private sanitizer = inject(DomSanitizer);

  /** Das Backend escaped HTML und prüft URLs selbst; Angulars Sanitizer würde sonst die IDs der Überschriften entfernen. */
  protected html = computed(() =>
    this.note.hasValue() ? this.sanitizer.bypassSecurityTrustHtml(this.note.value().html) : '');

  notFound = computed(() =>
    (this.note.error() as HttpErrorResponse | undefined)?.status === 404);

  protected hasErrors = computed(() =>
  (this.note.value()?.issues ?? []).some(i => i.severity === 'ERROR'));

  fields = computed(() => {
    if (!this.note.hasValue()) {
      return [];
    }
    const note = this.note.value();
    return Object.entries(note.frontmatter)
      .filter(([key, value]) => !HIDDEN_KEYS.has(key) && !STAT_KEYS.has(key) && isShown(value))
      .map(([key, value]) => ({
        key,
        label: fieldLabel(key),
        parts: toParts(value, note.links.filter(l => l.field === key), key, note.category),
      }));
  });

  constructor() {

    inject(VaultEvents).changes$.pipe(
      filter(c => {
        const watched = [this.path(), ...(this.note.hasValue() ? this.note.value().embeds : [])];
        return c.full || watched.some(p => c.upserted.includes(p) || c.removed.includes(p));
      }),
      takeUntilDestroyed(),
    ).subscribe(() => {
      this.reloadPending = true;
      this.note.reload();
    });

    effect(() => {
      const status = this.note.status();
      if (!this.reloadPending || status === 'reloading' || status === 'loading') {
        return;
      }
      this.reloadPending = false;
      if (status === 'resolved') {
        this.snackBar.open('Notiz wurde aktualisiert', undefined, { duration: 2000 });
      }
    });

    effect(() => {
      if (this.note.hasValue()) {
        this.title.setTitle(`${this.note.value().title} – Vault Keeper`);
      }
    });

    effect(() => {
      const id = this.fragment();
      if (!id || !this.note.hasValue()) {
        return;
      }
      // erst nach dem Rendern steht das HTML der Notiz im DOM
      afterNextRender(() => this.scrollTo(decodeURIComponent(id)), { injector: this.injector });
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

  protected goTo(id: string) {
    this.router.navigate([], { fragment: id, replaceUrl: true });
    this.scrollTo(id);   // auch beim zweiten Klick auf denselben Eintrag
  }

  private scrollTo(id: string) {
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
}

/**
 * Felder, die nur Obsidian und seine Plugins brauchen: Fantasy Statblocks (statblock, name),
 * das Aussehen der Notiz (cssclasses, obsidianUIMode, NoteIcon) und Bilder.
 */
const HIDDEN_KEYS = new Set([
  'category', 'aliases', 'tags',
  'statblock', 'name', 'cssclasses', 'obsidianUIMode', 'NoteIcon', 'image', 'token',
]);

/**
 * Leere Werte und verschachtelte Werte wie Bildkarten, Stufen oder Aktionen eines Monsters
 * stehen nicht in der Infobox, sie bekommen später eigene Darstellungen.
 */
function isShown(value: unknown): boolean {
  if (value == null || value === '') {
    return false;
  }
  if (Array.isArray(value)) {
    return value.length > 0 && value.every(v => v == null || typeof v !== 'object');
  }
  return typeof value !== 'object';
}
interface FieldPart {
  text: string;
  path?: string;
}

const WIKILINK = /\[\[([^\]|#]+)(?:#[^\]|]*)?(?:\|([^\]]+))?]]/g;
const SINGLE_WIKILINK = /^\[\[([^\]|#]+)(?:#[^\]|]*)?(?:\|([^\]]+))?]]$/;

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/;
const ISO_DATE_TIME = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/;

function formatDate(text: string): string | null {
  if (ISO_DATE.test(text)) {
    return new Date(`${text}T00:00:00`)
      .toLocaleDateString('de-DE', { day: 'numeric', month: 'long', year: 'numeric' });
  }
  if (ISO_DATE_TIME.test(text)) {
    return new Date(text)
      .toLocaleString('de-DE', { day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' });
  }
  return null;
}

function toParts(value: unknown, links: LinkView[], field: string, category: string | null): FieldPart[] {
  if (Array.isArray(value)) {
    return value.flatMap(element => toParts(element, links, field, category));
  }
  const text = String(value).trim();
  const date = formatDate(text);
  if (date) {
    return [{ text: date }];
  }
  const match = SINGLE_WIKILINK.exec(text);
  if (!match) {
    const plain = text.replace(WIKILINK, (_, target, alias) => alias ?? target);
    // Nur reine Codes übersetzen, Text mit eingebetteten Links bleibt wie er ist
    return [{ text: plain === text ? valueLabel(field, text, category) : plain }];
  }
  const [, target, alias] = match;
  const link = links.find(l => l.target === target.trim());
  return [{ text: alias ?? target, path: link?.targetPath ?? undefined }];
}

