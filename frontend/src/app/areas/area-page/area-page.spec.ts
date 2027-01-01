import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Component, signal } from '@angular/core';
import { NEVER, Observable, of, Subject } from 'rxjs';
import { BreakpointObserver } from '@angular/cdk/layout';
import { MatBottomSheet, MatBottomSheetRef } from '@angular/material/bottom-sheet';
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

/** Ziel für „ganze Notiz öffnen“; die Detailseite selbst ist hier egal. */
@Component({ template: '' })
class NoteStub {}

describe('AreaPage mit Vorschau', () => {
  let harness: RouterTestingHarness;
  let httpMock: HttpTestingController;

  async function setup(layout: 'side' | 'panel' | 'sheet') {
    const wide = layout === 'side';
    const narrow = layout === 'sheet';
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'bereich/:key', component: AreaPage },
          { path: 'notes/**', component: NoteStub },
        ], withComponentInputBinding()),
        provideHttpClient(), provideHttpClientTesting(),
        { provide: AreaStore, useValue: { areas: { hasValue: () => true }, list: signal([NPCS]) } },
        { provide: VaultEvents, useValue: { changes$: new Subject<VaultChange>(), connected: signal(false) } },
        { provide: BreakpointObserver, useValue: { isMatched: () => wide, observe: () => of({
          matches: true,
          breakpoints: { '(min-width: 1280px)': wide, '(max-width: 599.98px)': narrow },
        }) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  }

  afterEach(() => httpMock.verify());

  /** Die Vorschau lädt ihre Notiz selbst; hier zählt nur die Seite, also einfach beantworten. */
  function flushNotes() {
    httpMock.match(r => r.url.startsWith('/api/notes/')).forEach(r => r.flush({
      path: 'NPCs/Elsa Brandt.md', title: 'Elsa Brandt', category: 'npc', frontmatter: {}, tags: [],
      html: '', links: [], backlinks: [], embeds: [], toc: [], issues: [],
    }));
  }

  async function open(url: string) {
    const page = await harness.navigateByUrl(url, AreaPage);
    TestBed.tick();
    httpMock.expectOne('/api/areas/npcs/rows').flush(ROWS);
    await settle();
    return page;
  }

  const el = () => harness.routeNativeElement as HTMLElement;
  const url = () => decodeURIComponent(TestBed.inject(Router).url);
  const row = (title: string) =>
    [...el().querySelectorAll<HTMLElement>('tr.mat-mdc-row')].find(r => r.textContent?.includes(title))!;

  /**
   * Navigation, Laden der Vorschau und Rendern laufen nacheinander.
   * whenStable() allein würde auf die Anfrage der Vorschau warten, die hier erst beantwortet wird.
   */
  async function settle() {
    for (let i = 0; i < 5; i++) {
      TestBed.tick();
      flushNotes();
      await new Promise(resolve => setTimeout(resolve));
    }
    harness.detectChanges();
  }

  function key(k: string) {
    document.body.dispatchEvent(new KeyboardEvent('keydown', { key: k, bubbles: true }));
  }

  it('ein Klick auf eine Zeile setzt die Vorschau und markiert die Zeile', async () => {
    await setup('side');
    await open('/bereich/npcs');

    row('Elsa Brandt').click();
    await settle();

    expect(url()).toContain('preview=NPCs/Elsa Brandt.md');
    expect(row('Elsa Brandt').classList).toContain('selected');
    expect(el().querySelector('app-note-preview.side')).not.toBeNull();
  });

  it('ein Klick auf den Namen zählt einmal und navigiert nicht', async () => {
    await setup('side');
    await open('/bereich/npcs');

    row('Elsa Brandt').querySelector<HTMLAnchorElement>('td a')!.click();
    await settle();

    expect(url()).toBe('/bereich/npcs?preview=NPCs/Elsa Brandt.md');
  });

  it('ein zweiter Klick auf dieselbe Zeile öffnet die ganze Notiz', async () => {
    await setup('side');
    await open('/bereich/npcs?preview=NPCs/Elsa%20Brandt.md');

    row('Elsa Brandt').click();
    await settle();

    expect(url()).toBe('/notes/NPCs/Elsa Brandt');
  });

  it('zeigt die Vorschau bei mittlerer Breite als Panel', async () => {
    await setup('panel');
    await open('/bereich/npcs?preview=NPCs/Elsa%20Brandt.md');

    expect(el().querySelector('app-note-preview.panel')).not.toBeNull();
  });

  /** Das Bottom Sheet der Seite selbst, nicht das aus dem Root-Injector: MatBottomSheetModule bringt ein eigenes mit. */
  function fakeSheet(afterDismissed: Observable<void> = NEVER) {
    const dismiss = vi.fn();
    const sheet = harness.routeDebugElement!.injector.get(MatBottomSheet);
    const openSpy = vi.spyOn(sheet, 'open').mockReturnValue(
      { afterDismissed: () => afterDismissed, dismiss } as unknown as MatBottomSheetRef);
    return { openSpy, dismiss };
  }

  it('öffnet die Vorschau auf dem Handy als Bottom Sheet und entfernt sie beim Schließen', async () => {
    await setup('sheet');
    await open('/bereich/npcs');
    const dismissed = new Subject<void>();
    const { openSpy } = fakeSheet(dismissed);

    row('Elsa Brandt').click();
    await settle();

    expect(openSpy).toHaveBeenCalledTimes(1);
    expect(el().querySelector('app-note-preview')).toBeNull();

    dismissed.next();
    await settle();
    expect(url()).toBe('/bereich/npcs');
  });

  it('schließt das Bottom Sheet, wenn die Vorschau aus der Adresse verschwindet', async () => {
    await setup('sheet');
    await open('/bereich/npcs');
    const { dismiss } = fakeSheet();
    row('Elsa Brandt').click();
    await settle();

    await harness.navigateByUrl('/bereich/npcs');
    await settle();

    expect(dismiss).toHaveBeenCalled();
  });

  it('wechselt die Vorschau mit den Pfeiltasten und schließt sie mit Escape', async () => {
    await setup('side');
    await open('/bereich/npcs');

    key('ArrowDown');
    await settle();
    expect(url()).toContain('preview=NPCs/Elsa Brandt.md');

    key('ArrowDown');
    await settle();
    expect(url()).toContain('preview=NPCs/Varek der Graue.md');

    key('ArrowUp');
    await settle();
    expect(url()).toContain('preview=NPCs/Elsa Brandt.md');

    key('Escape');
    await settle();
    expect(url()).toBe('/bereich/npcs');
  });

  it('öffnet die Notiz der Vorschau mit Enter', async () => {
    await setup('side');
    await open('/bereich/npcs?preview=NPCs/Varek%20der%20Graue.md');

    key('Enter');
    await settle();

    expect(url()).toBe('/notes/NPCs/Varek der Graue');
  });

  it('ignoriert Tasten im Suchfeld', async () => {
    await setup('side');
    await open('/bereich/npcs');

    el().querySelector('input')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }));
    await settle();

    expect(url()).toBe('/bereich/npcs');
  });

  it('behält die Vorschau beim Zurücksetzen der Filter', async () => {
    await setup('side');
    await open('/bereich/npcs?q=gibtsnicht&preview=NPCs/Elsa%20Brandt.md&sort=-title');

    [...el().querySelectorAll<HTMLButtonElement>('button')]
      .find(b => b.textContent?.includes('Filter zurücksetzen'))!.click();
    await settle();

    expect(url()).toContain('preview=NPCs/Elsa Brandt.md');
    expect(url()).toContain('sort=-title');
    expect(url()).not.toContain('q=');
  });
});

describe('AreaPage für Monster und Zauber', () => {
  const MONSTERS: Area = {
    key: 'monsters', group: 'COMPENDIUM', label: 'Monster', icon: 'pets', category: 'monster', count: 4,
    columns: [{ field: 'cr', label: 'HG', type: 'CHALLENGE', filterable: true }],
  };
  const SPELLS: Area = {
    key: 'spells', group: 'COMPENDIUM', label: 'Zauber', icon: 'auto_fix_high', category: 'spell', count: 3,
    columns: [
      { field: 'level', label: 'Grad', type: 'NUMBER', filterable: true },
      { field: 'classes', label: 'Klassen', type: 'LIST', filterable: true },
    ],
  };
  const MONSTER_ROWS: AreaRow[] = [
    { path: 'M/Oger.md', title: 'Oger', values: { cr: '2' } },
    { path: 'M/Goblin.md', title: 'Goblin', values: { cr: '1/4' } },
    { path: 'M/Wolf.md', title: 'Wolf', values: { cr: '1/2' } },
    { path: 'M/Unbekannt.md', title: 'Unbekannt', values: {} },
  ];
  const SPELL_ROWS: AreaRow[] = [
    { path: 'Z/Feuerpfeil.md', title: 'Feuerpfeil', values: { level: 0, classes: ['sorcerer', 'wizard'] } },
    { path: 'Z/Heilen.md', title: 'Wunden heilen', values: { level: 1, classes: ['cleric'] } },
    { path: 'Z/Alt.md', title: 'Alter Zauber', values: { level: 3 } },
  ];

  let harness: RouterTestingHarness;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'bereich/:key', component: AreaPage }], withComponentInputBinding()),
        provideHttpClient(), provideHttpClientTesting(),
        { provide: AreaStore, useValue: { areas: { hasValue: () => true }, list: signal([MONSTERS, SPELLS]) } },
        { provide: VaultEvents, useValue: { changes$: new Subject<VaultChange>(), connected: signal(false) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => httpMock.verify());

  async function open(url: string) {
    const page = await harness.navigateByUrl(url, AreaPage);
    TestBed.tick();
    const key = /bereich\/(\w+)/.exec(url)![1];
    httpMock.expectOne(`/api/areas/${key}/rows`).flush(key === 'monsters' ? MONSTER_ROWS : SPELL_ROWS);
    await harness.fixture.whenStable();
    return page;
  }

  const el = () => harness.routeNativeElement as HTMLElement;
  const titles = () => [...el().querySelectorAll('td:first-child a')].map(a => a.textContent?.trim());

  it('sortiert nach Herausforderungsgrad mit Brüchen, Unbekanntes zuletzt', async () => {
    await open('/bereich/monsters?sort=cr');
    expect(titles()).toEqual(['Goblin', 'Wolf', 'Oger', 'Unbekannt']);
  });

  it('bietet die Herausforderungsgrade im Filter der Größe nach an', async () => {
    const page = await open('/bereich/monsters');

    expect(page.options()['cr'].map(o => o.value)).toEqual(['1/4', '1/2', '2']);
  });

  it('filtert den Herausforderungsgrad als Bereich', async () => {
    await open('/bereich/monsters?cr_min=1/2&cr_max=2');
    expect(titles()).toEqual(['Oger', 'Wolf']);
  });

  it('filtert mit nur einer Grenze', async () => {
    await open('/bereich/monsters?cr_max=1/2');
    expect(titles()).toEqual(['Goblin', 'Wolf']);
  });

  it('zeigt Grad 0 als Zaubertrick, auch im Filter', async () => {
    const page = await open('/bereich/spells');

    expect(el().querySelector('tr.mat-mdc-row')?.textContent).toContain('Zaubertrick');
    expect(page.options()['level'][0]).toEqual({ value: '0', label: 'Zaubertrick' });
  });

  it('filtert Zaubertricks über Grad 0 in der Adresse', async () => {
    await open('/bereich/spells?level=0');
    expect(titles()).toEqual(['Feuerpfeil']);
  });

  it('findet einen Zauber über eine Klasse in der Liste', async () => {
    await open('/bereich/spells?classes=wizard');
    expect(titles()).toEqual(['Feuerpfeil']);
  });

  it('erklärt, warum Zauber ohne Klassen fehlen, wenn nichts passt', async () => {
    await open('/bereich/spells?classes=druid');

    expect(el().textContent).toContain('Keine Treffer');
    expect(el().textContent).toContain('Notizen ohne Feld „Klassen“ werden bei diesem Filter nicht gezeigt');
  });
});

