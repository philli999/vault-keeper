import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { Subject } from 'rxjs';
import { HomePage } from './home-page';
import { Area, AreaRow } from '../../areas/area.model';
import { VaultChange, VaultEvents } from '../../shared/vault-events';

const ASCHE: AreaRow = {
  path: 'Kampagnen/Die Asche von Dornbach.md', title: 'Die Asche von Dornbach',
  values: { status: 'active', module: { text: 'Die Alte Mine', path: 'Abenteuer/Die Alte Mine.md' } },
};
const ALT: AreaRow = { path: 'Kampagnen/Alte Runde.md', title: 'Alte Runde', values: { status: 'finished' } };
const PAUSE: AreaRow = { path: 'Kampagnen/Bergfest.md', title: 'Bergfest', values: { status: 'paused' } };

function area(key: string, group: Area['group'], label: string, count: number): Area {
  return { key, group, label, icon: 'pets', category: key, columns: [], count };
}

const AREAS: Area[] = [
  area('campaigns', 'CAMPAIGNS', 'Kampagnen', 3),
  area('monsters', 'COMPENDIUM', 'Monster', 12),
  area('spells', 'COMPENDIUM', 'Zauber', 40),
  area('npcs', 'WORLD', 'NPCs', 7),
];

describe('HomePage', () => {
  let fixture: ComponentFixture<HomePage>;
  let httpMock: HttpTestingController;
  let changes: Subject<VaultChange>;

  beforeEach(() => {
    changes = new Subject<VaultChange>();
    TestBed.configureTestingModule({
      imports: [HomePage],
      providers: [
        provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
        { provide: VaultEvents, useValue: { changes$: changes, connected: signal(false) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(HomePage);
  });

  afterEach(() => httpMock.verify());

  async function load(campaigns: AreaRow[] = [ASCHE], areas: Area[] = AREAS) {
    TestBed.tick();
    httpMock.expectOne('/api/areas/campaigns/rows').flush(campaigns);
    httpMock.expectOne('/api/areas').flush(areas);
    httpMock.expectOne('/api/issues').flush([]);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  function cardTitles(el: HTMLElement): string[] {
    return [...el.querySelectorAll('.campaigns mat-card-title')].map(t => t.textContent?.trim() ?? '');
  }

  it('zeigt eine Kampagne als Karte mit Status und Abenteuer', async () => {
    const el = await load();

    const card = el.querySelector('.campaigns mat-card')!;
    expect(card.textContent).toContain('Die Asche von Dornbach');
    expect(card.querySelector('mat-card-subtitle')?.textContent).toContain('läuft');
    const module = card.querySelector<HTMLAnchorElement>('mat-card-content a');
    expect(module?.textContent).toBe('Die Alte Mine');
    expect(module?.getAttribute('href')).toContain('Alte%20Mine');
  });

  it('verlinkt die Übersicht auf die Kampagnen-Notiz', async () => {
    const el = await load();

    const links = [...el.querySelectorAll<HTMLAnchorElement>('.campaigns mat-card-actions a')];
    expect(links.map(a => a.textContent?.trim())).toEqual(['Übersicht']);
    expect(links[0].getAttribute('href')).toContain('Die%20Asche%20von%20Dornbach');
  });

  it('lässt den Spieltisch bis #20 deaktiviert', async () => {
    const el = await load();

    const button = [...el.querySelectorAll<HTMLButtonElement>('.campaigns button')]
      .find(b => b.textContent?.includes('Zum Spieltisch'));
    expect(button?.disabled).toBe(true);
  });

  it('sortiert laufende vor pausierten vor beendeten Kampagnen', async () => {
    const el = await load([ALT, PAUSE, ASCHE]);

    expect(cardTitles(el)).toEqual(['Die Asche von Dornbach', 'Bergfest', 'Alte Runde']);
  });

  it('zeigt ohne Kampagnen einen Hinweis, wie man eine anlegt', async () => {
    const el = await load([]);

    expect(el.querySelector('.campaigns mat-card')).toBeNull();
    expect(el.querySelector('.campaigns')?.textContent).toContain('category: campaign');
  });

  it('zeigt die Bereiche je Gruppe mit ihrer Zahl, ohne die Kampagnen', async () => {
    const el = await load();

    const groups = [...el.querySelectorAll('.groups mat-card')];
    const titles = groups.map(g => g.querySelector('mat-card-title')?.textContent?.trim());
    expect(titles).toEqual(['Kompendium', 'Welt', 'Werkzeuge']);

    const monster = [...groups[0].querySelectorAll<HTMLAnchorElement>('a')]
      .find(a => a.textContent?.includes('Monster'))!;
    expect(monster.textContent).toContain('12');
    expect(monster.getAttribute('href')).toBe('/bereich/monsters');
  });

  it('zeigt die Zahl der Warnungen bei den Werkzeugen', async () => {
    TestBed.tick();
    httpMock.expectOne('/api/areas/campaigns/rows').flush([]);
    httpMock.expectOne('/api/areas').flush(AREAS);
    httpMock.expectOne('/api/issues').flush([
      { path: 'a.md', title: 'a', severity: 'WARNING', message: 'x' },
      { path: 'b.md', title: 'b', severity: 'ERROR', message: 'y' },
    ]);
    await fixture.whenStable();

    const warnungen = [...fixture.nativeElement.querySelectorAll('.groups a') as NodeListOf<HTMLAnchorElement>]
      .find(a => a.textContent?.includes('Warnungen'))!;
    expect(warnungen.textContent).toContain('2');
  });

  it('zeigt einen Fehler, wenn die Kampagnen nicht laden, und trotzdem die Bereiche', async () => {
    TestBed.tick();
    httpMock.expectOne('/api/areas/campaigns/rows').flush('kaputt', { status: 500, statusText: 'Server Error' });
    httpMock.expectOne('/api/areas').flush(AREAS);
    httpMock.expectOne('/api/issues').flush([]);
    await fixture.whenStable();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Die Kampagnen konnten nicht geladen werden');
    expect(el.textContent).toContain('Monster');
  });

  it('lädt Kampagnen und Bereiche neu, wenn sich der Vault ändert', async () => {
    await load();

    changes.next({ upserted: ['Kampagnen/Bergfest.md'], removed: [], full: false });
    TestBed.tick();
    httpMock.expectOne('/api/areas/campaigns/rows').flush([ASCHE, PAUSE]);
    httpMock.expectOne('/api/areas').flush(AREAS);
    httpMock.match('/api/issues').forEach(r => r.flush([]));
    await fixture.whenStable();

    expect(cardTitles(fixture.nativeElement)).toEqual(['Die Asche von Dornbach', 'Bergfest']);
  });
});
