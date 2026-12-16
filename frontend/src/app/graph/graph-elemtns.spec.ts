import { toElements } from './graph-elements';
import { Graph } from './graph.model';

const graph: Graph = {
  nodes: [
    { id: 'NPCs/Elsa Brandt.md', label: 'Elsa Brandt', category: 'npc', degree: 1 },
    { id: 'Sonstiges/Leer.md', label: 'Leer', category: null, degree: 1 },
  ],
  edges: [{ source: 'NPCs/Elsa Brandt.md', target: 'Sonstiges/Leer.md' }],
};

describe('toElements', () => {
  const elements = toElements(graph);

  it('macht aus zwei Knoten und einer Kante drei Elemente', () => {
    expect(elements).toHaveLength(3);
  });

  it('nimmt die Kategorie als Klasse', () => {
    expect(elements[0].classes).toBe('npc');
    expect(elements[0].data.id).toBe('NPCs/Elsa Brandt.md');
  });

  it('gibt Notizen ohne Kategorie die Klasse none', () => {
    expect(elements[1].classes).toBe('none');
  });

  it('baut die ID der Kante aus Quelle und Ziel', () => {
    expect(elements[2].data).toEqual({
      id: 'NPCs/Elsa Brandt.md->Sonstiges/Leer.md',
      source: 'NPCs/Elsa Brandt.md',
      target: 'Sonstiges/Leer.md',
    });
  });

  it('unterscheidet Hin- und Rückrichtung', () => {
    const both = toElements({
      nodes: [],
      edges: [{ source: 'a', target: 'b' }, { source: 'b', target: 'a' }],
    });
    expect(both[0].data.id).not.toBe(both[1].data.id);
  });
});
