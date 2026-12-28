import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { Subject } from 'rxjs';
import { folderOf, IssuePage, WHOLE_VAULT } from './issue-page';
import { Issue } from '../issue.model';
import { VaultChange, VaultEvents } from '../../shared/vault-events';

const ISSUES: Issue[] = [
  { path: 'Module/Kapitel 1.md', title: 'Kapitel 1', severity: 'ERROR', message: 'YAML ungültig in Zeile 3' },
  { path: 'Module/Kapitel 2.md', title: 'Kapitel 2', severity: 'WARNING', message: 'Pflichtfeld adventure fehlt (chapter)' },
  { path: 'Welt/Dornbach.md', title: 'Dornbach', severity: 'WARNING', message: 'Pflichtfeld kind fehlt (location)' },
  { path: null, title: null, severity: 'WARNING', message: 'Name Greta ist mehrfach vergeben' },
];

describe('IssuePage', () => {
  let fixture: ComponentFixture<IssuePage>;
  let httpMock: HttpTestingController;
  let changes: Subject<VaultChange>;

  beforeEach(() => {
    changes = new Subject<VaultChange>();
    TestBed.configureTestingModule({
      imports: [IssuePage],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: VaultEvents, useValue: { changes$: changes, connected: signal(false) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(IssuePage);
  });

  afterEach(() => httpMock.verify());

  async function load(issues: Issue[] = ISSUES) {
    TestBed.tick();
    httpMock.expectOne('/api/issues').flush(issues);
    await fixture.whenStable();
  }

  function groupNames(): string[] {
    return [...fixture.nativeElement.querySelectorAll('h2')]
      .map((h: HTMLElement) => h.firstChild?.textContent?.trim() ?? '');
  }

  function rows(): string[] {
    return [...fixture.nativeElement.querySelectorAll('li')].map((li: HTMLElement) => li.textContent ?? '');
  }

  it('gruppiert nach erstem Ordner, Ganzer Vault am Ende', async () => {
    await load();

    expect(groupNames()).toEqual(['Module', 'Welt', WHOLE_VAULT]);
    expect(fixture.nativeElement.querySelector('h2 .count').textContent.trim()).toBe('2');
  });

  it('verlinkt Notizen, aber nicht Warnungen ohne Pfad', async () => {
    await load();

    const links = [...fixture.nativeElement.querySelectorAll('li a')].map((a: HTMLAnchorElement) => a.textContent);
    expect(links).toEqual(['Kapitel 1', 'Kapitel 2', 'Dornbach']);
  });

  it('der Filter Fehler blendet Warnungen aus', async () => {
    await load();

    const fehler = [...fixture.nativeElement.querySelectorAll('mat-button-toggle button')]
      .find((b: HTMLButtonElement) => b.textContent?.includes('Fehler')) as HTMLButtonElement;
    fehler.click();
    await fixture.whenStable();

    expect(rows()).toHaveLength(1);
    expect(rows()[0]).toContain('YAML ungültig');
    expect(groupNames()).toEqual(['Module']);
  });

  it('die Suche findet eine Warnung über ein Wort aus der Meldung', async () => {
    await load();

    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    input.value = 'KIND';
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();

    expect(rows()).toHaveLength(1);
    expect(rows()[0]).toContain('Dornbach');
  });

  it('die Suche durchsucht auch den Pfad', async () => {
    await load();

    fixture.componentInstance.query.set('welt/');
    await fixture.whenStable();

    expect(groupNames()).toEqual(['Welt']);
  });

  it('zeigt einen Hinweis, wenn der Filter nichts findet', async () => {
    await load();

    fixture.componentInstance.query.set('gibt es nicht');
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Keine Treffer');
  });

  it('zeigt einen sauberen Vault an', async () => {
    await load([]);

    expect(fixture.nativeElement.textContent).toContain('der Vault ist sauber');
  });

  it('ein Ereignis aus VaultEvents lädt die Warnungen neu', async () => {
    await load();

    changes.next({ upserted: ['Welt/Dornbach.md'], removed: [], full: false });
    TestBed.tick();
    httpMock.expectOne('/api/issues').flush(ISSUES.slice(0, 1));
    await fixture.whenStable();

    expect(rows()).toHaveLength(1);
  });
});

describe('folderOf', () => {
  it('nimmt den ersten Ordner', () => expect(folderOf('Welt/Orte/Dornbach.md')).toBe('Welt'));
  it('Notizen ohne Ordner liegen in der Wurzel', () => expect(folderOf('README.md')).toBe('Vault-Wurzel'));
  it('ohne Pfad gilt die Warnung für den ganzen Vault', () => expect(folderOf(null)).toBe(WHOLE_VAULT));
});
