import { HttpErrorResponse } from '@angular/common/http';
import { afterNextRender, Component, computed, effect, inject, Injector, input } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NoteApi } from '../note-api';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatChipsModule } from '@angular/material/chips';
import { categoryLabel } from '../categories';
import { noteUrl } from '../note-path-matcher';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { VaultEvents } from '../../shared/vault-events';
import { MatSnackBar } from '@angular/material/snack-bar';
import { NoteView } from '../note-view/note-view';

@Component({
  imports: [MatProgressBarModule, MatChipsModule, RouterLink, NoteView],
  selector: 'app-note-detail',
  styleUrl: './note-detail.scss',
  templateUrl: './note-detail.html',
})
export class NoteDetail {
  private api = inject(NoteApi);
  private title = inject(Title);
  private snackBar = inject(MatSnackBar);
  private injector = inject(Injector);
  private fragment = toSignal(inject(ActivatedRoute).fragment, { initialValue: null });
  private reloadPending = false;


  protected router = inject(Router);
  protected categoryLabel = categoryLabel;
  protected noteUrl = noteUrl;

  path = input.required<string>();
  note = this.api.detail(this.path);


  notFound = computed(() =>
    (this.note.error() as HttpErrorResponse | undefined)?.status === 404);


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



  private scrollTo(id: string) {
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
}



