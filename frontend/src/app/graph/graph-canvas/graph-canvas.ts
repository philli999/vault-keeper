import { Component, input, output, viewChild, ElementRef, signal, afterNextRender, effect, inject, DestroyRef } from "@angular/core";
import cytoscape, { Core } from "cytoscape";
import { toElements } from "../graph-elements";
import { Graph } from "../graph.model";
import { graphStyle } from '../graph-style';

@Component({
  selector: 'app-graph-canvas',
  template: '<div #container class="container"></div>',
  styles: [':host { display: block; } .container { width: 100%; height: 100%; }'],
})
export class GraphCanvas {
  readonly graph = input.required<Graph>();
  readonly nodeSelected = output<string>();

  private container = viewChild.required<ElementRef<HTMLElement>>('container');
  private cy = signal<Core | undefined>(undefined);

  constructor() {
    afterNextRender(() => {
      const cy = cytoscape({
        container: this.container().nativeElement,
        wheelSensitivity: 0.2,
        style: graphStyle(),
      });
      cy.on('tap', 'node', event => this.nodeSelected.emit(event.target.id()));
      this.cy.set(cy);
    });

    effect(() => {
      const cy = this.cy();
      if (!cy) return;
      cy.json({ elements: toElements(this.graph()) });
      cy.layout({ name: 'cose', animate: false }).run();
    });

    const darkMode = matchMedia('(prefers-color-scheme: dark)');
    const restyle = () => this.cy()?.style(graphStyle());
    darkMode.addEventListener('change', restyle);

    inject(DestroyRef).onDestroy(() => {
      darkMode.removeEventListener('change', restyle);
      this.cy()?.destroy();
    });
  }
}
