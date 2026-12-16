import { httpResource } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { noteUrl } from '../../notes/note-path-matcher';
import { GraphCanvas } from '../graph-canvas/graph-canvas';
import { Graph } from '../graph.model';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CATEGORIES } from '../../notes/categories';
import { VaultEvents } from '../../shared/vault-events';

@Component({
   imports: [GraphCanvas, MatProgressBarModule, MatChipsModule, MatFormFieldModule, MatInputModule, MatIconModule],
  selector: 'app-graph-page',
  styleUrl: './graph-page.scss',
  templateUrl: './graph-page.html',
})
export class GraphPage {
  private router = inject(Router);
  protected graph = httpResource<Graph>(() => '/api/graph');
  protected categories = CATEGORIES;
  protected hidden = signal<ReadonlySet<string>>(new Set());
  protected focus = signal<string | null>(null);

  constructor() {
    inject(VaultEvents).changes$.pipe(takeUntilDestroyed())
      .subscribe(() => this.graph.reload());
  }

  open(path: string) {
    this.router.navigateByUrl(noteUrl(path));
  }

  setVisible(category: string, visible: boolean) {
    this.hidden.update(current => {
      const next = new Set(current);
      if (visible) next.delete(category); else next.add(category);
      return next;
    });
  }

  search(term: string) {
    const query = term.trim().toLowerCase();
    if (!query || !this.graph.hasValue()) return;
    const node = this.graph.value().nodes.find(n => n.label.toLowerCase().includes(query));
    this.focus.set(node?.id ?? null);
  }
}
