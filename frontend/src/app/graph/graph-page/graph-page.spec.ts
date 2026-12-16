import { Component, input, output, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { By } from '@angular/platform-browser';
import { provideRouter, Router } from '@angular/router';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatChipOptionHarness } from '@angular/material/chips/testing';
import { Subject } from 'rxjs';
import { GraphPage } from './graph-page';
import { GraphCanvas } from '../graph-canvas/graph-canvas';
import { Graph } from '../graph.model';
import { VaultChange, VaultEvents } from '../../shared/vault-events';

@Component({ selector: 'app-graph-canvas', template: '' })
class FakeGraphCanvas {
  readonly graph = input<Graph>();
  readonly hiddenCategories = input<ReadonlySet<string>>();
  readonly focus = input<string | null>();
  readonly nodeSelected = output<string>();
}

const GRAPH: Graph = {
  nodes: [
    { id: 'Monster/Goblin.md', label: 'Goblin', category: 'monster', degree: 1 },
    { id: 'Orte/Dornbach.md', label: 'Dornbach', category: 'location', degree: 1 },
  ],
  edges: [{ source: 'Monster/Goblin.md', target: 'Orte/Dornbach.md' }],
};

describe('GraphPage', () => {
  let fixture: ComponentFixture<GraphPage>;
  let httpMock: HttpTestingController;
  let changes: Subject<VaultChange>;

  beforeEach(() => {
    changes = new Subject<VaultChange>();
    TestBed.configureTestingModule({
      imports: [GraphPage],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: VaultEvents, useValue: { changes$: changes, connected: signal(false) } },
      ],
    });
    TestBed.overrideComponent(GraphPage, {
      remove: { imports: [GraphCanvas] },
      add: { imports: [FakeGraphCanvas] },
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(GraphPage);
  });

  afterEach(() => httpMock.verify());

  async function loadGraph() {
    TestBed.tick();
    httpMock.expectOne('/api/graph').flush(GRAPH);
    await fixture.whenStable();
  }

  function canvas(): FakeGraphCanvas {
    return fixture.debugElement.query(By.directive(FakeGraphCanvas)).componentInstance;
  }

  it('gibt den geladenen Graphen an den Canvas', async () => {
    await loadGraph();
    expect(canvas().graph()).toEqual(GRAPH);
  });

  it('öffnet die Notiz bei einem Klick auf den Knoten', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await loadGraph();

    canvas().nodeSelected.emit('Monster/Goblin.md');

    expect(navigate).toHaveBeenCalledWith('/notes/Monster/Goblin');
  });

  it('blendet Monster über den Chip aus', async () => {
    await loadGraph();
    const loader = TestbedHarnessEnvironment.loader(fixture);
    const chip = await loader.getHarness(MatChipOptionHarness.with({ text: /Monster/ }));

    await chip.deselect();
    await fixture.whenStable();

    expect([...canvas().hiddenCategories()!]).toEqual(['monster']);
  });

  it('fokussiert den ersten Treffer der Suche', async () => {
    await loadGraph();

    fixture.componentInstance.search('dorn');
    await fixture.whenStable();

    expect(canvas().focus()).toBe('Orte/Dornbach.md');
  });

  it('lädt neu, wenn sich der Vault ändert', async () => {
    await loadGraph();

    changes.next({ upserted: ['Monster/Goblin.md'], removed: [], full: false });
    TestBed.tick();
    httpMock.expectOne('/api/graph').flush(GRAPH);
    await fixture.whenStable();

    expect(canvas()).toBeTruthy();
  });

  it('zeigt einen Fehler, wenn der Graph nicht lädt', async () => {
    TestBed.tick();
    httpMock.expectOne('/api/graph').flush('kaputt', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Der Graph konnte nicht geladen werden');
  });
});
