import { httpResource } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { noteUrl } from '../../notes/note-path-matcher';
import { GraphCanvas } from '../graph-canvas/graph-canvas';
import { Graph } from '../graph.model';

@Component({
  imports: [GraphCanvas, MatProgressBarModule],
  selector: 'app-graph-page',
  styleUrl: './graph-page.scss',
  templateUrl: './graph-page.html',
})
export class GraphPage {
  private router = inject(Router);
  protected graph = httpResource<Graph>(() => '/api/graph');

  open(path: string) {
    this.router.navigateByUrl(noteUrl(path));
  }
}
