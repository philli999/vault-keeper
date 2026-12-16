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
  readonly hiddenCategories = input<ReadonlySet<string>>(new Set());
  readonly focus = input<string | null>(null);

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
      cy.on('mouseover', 'node', event => {
        cy.elements().addClass('faded');
        event.target.closedNeighborhood().removeClass('faded');
      });
      cy.on('mouseout', 'node', () => cy.elements().removeClass('faded'));
    });

    effect(() => {
      const cy = this.cy();
      if (!cy) return;
      const positions = new Map(cy.nodes().map(n => [n.id(), { ...n.position() }]));
      const elements = toElements(this.graph()).map(el =>
        el.data.id && positions.has(el.data.id) ? { ...el, position: positions.get(el.data.id) } : el);
      cy.json({ elements });
      const first = positions.size === 0;
      cy.layout({ name: 'cose', randomize: first, animate: !first }).run();
    });

    effect(() => {
      const cy = this.cy();
      const hidden = this.hiddenCategories();
      this.graph();
      if (!cy) return;
      cy.nodes().removeClass('hidden');
      cy.nodes().filter(n => hidden.has(n.data('category') ?? 'none')).addClass('hidden');
    });

    effect(() => {
      const cy = this.cy();
      const id = this.focus();
      this.graph();
      if (!cy || !id) return;
      const node = cy.$id(id);
      if (node.empty()) return;
      cy.elements().unselect();
      node.select();
      cy.animate({ center: { eles: node }, zoom: 1.5 }, { duration: 400 });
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
