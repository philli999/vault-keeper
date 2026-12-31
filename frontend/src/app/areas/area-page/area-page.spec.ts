import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { signal } from '@angular/core';
import { Subject } from 'rxjs';
import { AreaPage } from './area-page';
import { AreaStore } from '../area-store';
import { Area, AreaRow } from '../area.model';
import { VaultChange, VaultEvents } from '../../shared/vault-events';

const NPCS: Area = {
  key: 'npcs', group: 'WORLD', label: 'NPCs', icon: 'person', category: 'npc', count: 3,
  columns: [
    { field: 'role', label: 'Rolle', type: 'TEXT', filterable: false },
    { field: 'attitude', label: 'Haltung', type: 'CODE', filterable: true },
    { field: 'location', label: 'Ort', type: 'LINK', filterable: false },
  ],
};

const ROWS: AreaRow[] = [
  { path: 'NPCs/Elsa Brandt.md', title: 'Elsa Brandt',
    values: { role: 'Hauptfrau', attitude: 'neutral', location: { text: 'Dornbach', path: 'Orte/Dornbach.md' } } },
  { path: 'NPCs/Varek der Graue.md', title: 'Varek der Graue', values: { role: 'Anführer', attitude: 'hostile' } },
  { path: 'NPCs/Dimly Eisenhand.md', title: 'Dimly Eisenhand', values: { attitude: 'friendly' } },
];

describe('AreaPage', () => {
  let harness: RouterTestingHarness;
  let httpMock: HttpTestingController;
  let changes: Subject<VaultChange>;

  beforeEach(async () => {
    changes = new Subject<VaultChange>();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'bereich/:key', component: AreaPage }], withComponentInputBinding()),
        provideHttpClient(), provideHttpClientTesting(),
        { provide: AreaStore, useValue: { areas: { hasValue: () => true }, list: signal([NPCS]) } },
        { provide: VaultEvents, useValue: { changes$: changes, connected: signal(false) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => httpMock.verify());

  async function open(url: string, rows: AreaRow[] = ROWS) {
    const page = await harness.navigateByUrl(url, AreaPage);
    TestBed.tick();
    httpMock.expectOne(r => r.url.startsWith('/api/areas/')).flush(rows);
    await harness.fixture.whenStable();
    return page;
  }

  const el = () => harness.routeNativeElement as HTMLElement;
  const headers = () => [...el().querySelectorAll('th')].map(th => th.textContent?.trim());
  const titles = () => [...el().querySelectorAll('td:first-child a')].map(a => a.textContent?.trim());

  it('zeigt die Spalten des Bereichs in ihrer Reihenfolge', async () => {
    await open('/bereich/npcs');

    expect(el().querySelector('h1')?.textContent).toBe('NPCs');
    expect(headers()).toEqual(['Name', 'Rolle', 'Haltung', 'Ort']);
    expect(titles()).toEqual(['Elsa Brandt', 'Varek der Graue', 'Dimly Eisenhand']);
  });

  it('lädt die Zeilen des Bereichs aus der Adresse', async () => {
    await harness.navigateByUrl('/bereich/npcs', AreaPage);
    TestBed.tick();

    httpMock.expectOne('/api/areas/npcs/rows').flush(ROWS);
  });

  it('zeigt Codes übersetzt und Links als Links', async () => {
    await open('/bereich/npcs');

    const firstRow = el().querySelector('tr.mat-mdc-row')!;
    expect(firstRow.textContent).toContain('neutral');
    expect(el().textContent).toContain('feindselig');
    expect(firstRow.querySelector('a[href="/notes/Orte/Dornbach"]')?.textContent).toBe('Dornbach');
  });

  it('filtert nach einem Wert aus der Adresse', async () => {
    await open('/bereich/npcs?attitude=hostile');

    expect(titles()).toEqual(['Varek der Graue']);
  });

  it('bietet im Filter die übersetzten Werte aller Zeilen an', async () => {
    const page = await open('/bereich/npcs?attitude=hostile');

    expect(page.options()['attitude']).toEqual([
      { value: 'hostile', label: 'feindselig' },
      { value: 'friendly', label: 'freundlich' },
      { value: 'neutral', label: 'neutral' },
    ]);
  });

  it('sucht im Titel ohne Groß- und Kleinschreibung', async () => {
    await open('/bereich/npcs?q=EISEN');

    expect(titles()).toEqual(['Dimly Eisenhand']);
  });

  it('sortiert nach der Spalte aus der Adresse, leere Zellen zuletzt', async () => {
    await open('/bereich/npcs?sort=role');
    expect(titles()).toEqual(['Varek der Graue', 'Elsa Brandt', 'Dimly Eisenhand']);

    // Gleicher Bereich, nur andere Parameter: keine neue Anfrage, nur neu sortiert
    await harness.navigateByUrl('/bereich/npcs?sort=-title');
    await harness.fixture.whenStable();
    expect(titles()).toEqual(['Varek der Graue', 'Elsa Brandt', 'Dimly Eisenhand']);
  });

  it('schreibt die Sortierung bei einem Klick auf die Überschrift in die Adresse', async () => {
    await open('/bereich/npcs?attitude=hostile');

    const haltung = [...el().querySelectorAll<HTMLElement>('th')].find(th => th.textContent?.includes('Haltung'))!;
    haltung.querySelector<HTMLElement>('.mat-sort-header-container')!.click();
    await harness.fixture.whenStable();

    const url = TestBed.inject(Router).url;
    expect(url).toContain('sort=attitude');
    expect(url).toContain('attitude=hostile');
  });

  it('setzt die Filter zurück und behält die Sortierung', async () => {
    await open('/bereich/npcs?q=gibtsnicht&attitude=hostile&sort=-title');

    expect(el().textContent).toContain('Keine Treffer für diese Filter');
    [...el().querySelectorAll<HTMLButtonElement>('button')]
      .find(b => b.textContent?.includes('Filter zurücksetzen'))!.click();
    await harness.fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/bereich/npcs?sort=-title');
  });

  it('zeigt einen Hinweis bei einem leeren Bereich', async () => {
    await open('/bereich/npcs', []);

    expect(el().textContent).toContain('Keine Notizen in diesem Bereich');
  });

  it('zeigt einen unbekannten Bereich als nicht gefunden', async () => {
    await open('/bereich/gibts-nicht', []);

    expect(el().querySelector('h1')?.textContent).toBe('Bereich nicht gefunden');
  });

  it('lädt neu, wenn sich der Vault ändert', async () => {
    await open('/bereich/npcs');

    changes.next({ upserted: ['NPCs/Neu.md'], removed: [], full: false });
    TestBed.tick();
    httpMock.expectOne('/api/areas/npcs/rows').flush([...ROWS, { path: 'NPCs/Neu.md', title: 'Neu', values: {} }]);
    await harness.fixture.whenStable();

    expect(titles()).toContain('Neu');
  });
});
