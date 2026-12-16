import { Graph } from "./graph.model";
import type { ElementDefinition } from 'cytoscape';

export function toElements(graph: Graph): ElementDefinition[] {
  return [
    ...graph.nodes.map(n => ({ data: { ...n }, classes: n.category ?? 'none' })),
    ...graph.edges.map(e => ({ data: { id: `${e.source}->${e.target}`, ...e } })),
  ];
}
