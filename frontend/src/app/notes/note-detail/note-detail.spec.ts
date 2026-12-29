import { TestBed, ComponentFixture } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { NoteDetail } from './note-detail';
import { NoteDetail as NoteDetailDto } from '../note.model';
import { Subject } from 'rxjs';
import { VaultChange, VaultEvents } from '../../shared/vault-events';
import { signal } from '@angular/core';
import { Issue } from '../../issues/issue.model';

const URL = '/api/notes/NPCs/Elsa%20Brandt.md';

const elsa: NoteDetailDto = {
  path: 'NPCs/Elsa Brandt.md',
  title: 'Elsa Brandt',
  category: 'npc',
  frontmatter: { category: 'npc', location: '[[Dornbach]]' },
  tags: [],
  html: '<p>Lebt in <a href="/notes/Orte/Dornbach">Dornbach</a>.</p>',
  links: [],
  backlinks: [{ path: 'NPCs/Harbin Oster.md', title: 'Harbin Oster' }],
  embeds: [],
  toc: [],
  issues: []
};

describe('NoteDetail', () => {
  let fixture: ComponentFixture<NoteDetail>;
  let httpMock: HttpTestingController;
  let changes: Subject<VaultChange>;

  beforeEach(() => {
    changes = new Subject<VaultChange>();
    TestBed.configureTestingModule({
      imports: [NoteDetail],
      providers: [
        provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
        { provide: VaultEvents, useValue: { changes$: changes, connected: signal(false) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(NoteDetail);
    fixture.componentRef.setInput('path', 'NPCs/Elsa Brandt.md');
  });

  afterEach(() => httpMock.verify());

  async function respond(body: NoteDetailDto) {
    TestBed.tick();
    httpMock.expectOne(URL).flush(body);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('zeigt Titel, Frontmatter und Backlinks', async () => {
    const el = await respond(elsa);

    expect(el.querySelector('h1')?.textContent).toContain('Elsa Brandt');
    expect(el.querySelector('dl')?.textContent).toContain('Dornbach');
    expect(el.querySelector('dl')?.textContent).not.toContain('[[');
    expect(el.textContent).toContain('Verweise auf diese Notiz');
    expect(el.textContent).toContain('Harbin Oster');
  });

  it('zeigt bei 404 einen eigenen Hinweis', async () => {
    TestBed.tick();
    httpMock.expectOne(URL).flush('Not Found', { status: 404, statusText: 'Not Found' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Diese Notiz gibt es nicht');
  });

  it('navigiert bei Klick auf einen Wikilink innerhalb der App', async () => {
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    const el = await respond(elsa);

    el.querySelector<HTMLAnchorElement>('.note-body a')!.click();

    expect(navigate).toHaveBeenCalledWith('/notes/Orte/Dornbach');
  });

  it('lässt den Abschnitt ohne Backlinks weg', async () => {
    const el = await respond({ ...elsa, backlinks: [] });

    expect(el.textContent).not.toContain('Verweise auf diese Notiz');
  });

  it('lädt neu, wenn sich die Notiz ändert', async () => {
    await respond(elsa);

    changes.next({ upserted: ['NPCs/Elsa Brandt.md'], removed: [], full: false });
    TestBed.tick();
    httpMock.expectOne(URL).flush({ ...elsa, title: 'Elsa Brandt (neu)' });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('h1')?.textContent).toContain('(neu)');
  });

  it('lädt nicht neu, wenn sich eine andere Notiz ändert', async () => {
    await respond(elsa);

    changes.next({ upserted: ['Orte/Dornbach.md'], removed: [], full: false });
    TestBed.tick();
    // keine zweite Anfrage: verify() im afterEach prüft das
  });

  it('zeigt ein Datum aus der Frontmatter deutsch an', async () => {
    const el = await respond({ ...elsa, frontmatter: { category: 'session', played_on: '2026-10-24' } });

    expect(el.textContent).toContain('Gespielt am');
    expect(el.textContent).toContain('24. Oktober 2026');
  });

  it('zeigt keine Felder, die nur Obsidian braucht, und keine verschachtelten Werte', async () => {
    const el = await respond({
      ...elsa, frontmatter: {
        category: 'npc', extends: 'Spion', statblock: true, name: 'Elsa Brandt',
        cssclasses: ['json5e-note'], items: [],
        cards: [{ image: '[[Dornbach.png]]', title: 'Dorf', link: '[[Dornbach]]' }],
      }
    });
    const fields = el.querySelector('dl')?.textContent ?? '';

    expect(fields).toContain('Werte von');
    expect(fields).toContain('Spion');
    expect(fields).not.toContain('statblock');
    expect(fields).not.toContain('json5e-note');
    expect(fields).not.toContain('[object Object]');
    expect(fields).not.toContain('Gegenstände');
  });

  it('behält die IDs der Überschriften', async () => {
    const el = await respond({ ...elsa, html: '<h2 id="geschichte">Geschichte</h2>' });

    expect(el.querySelector('.note-body h2')?.id).toBe('geschichte');
  });

  it('springt beim Klick im Inhaltsverzeichnis zur Überschrift', async () => {
    const scroll = vi.fn();
    Element.prototype.scrollIntoView = scroll;
    const el = await respond({
      ...elsa,
      html: '<h2 id="geschichte">Geschichte</h2><h2 id="wachen">Wachen</h2>',
      toc: [
        { level: 2, text: 'Geschichte', id: 'geschichte' },
        { level: 2, text: 'Wachen', id: 'wachen' },
      ],
    });

    (el.querySelectorAll<HTMLButtonElement>('.toc button')[1]).click();

    expect(scroll).toHaveBeenCalled();
  });

  it('zeigt Auswahlwerte deutsch an', async () => {
    const el = await respond({
      ...elsa, frontmatter: { category: 'npc', status: 'dead', attitude: 'hostile', gender: 'female' },
    });
    const fields = el.querySelector('dl')?.textContent ?? '';

    expect(fields).toContain('tot');
    expect(fields).toContain('feindselig');
    expect(fields).toContain('weiblich');
    expect(fields).not.toContain('hostile');
  });

  it('übersetzt status je nach Kategorie der Notiz', async () => {
    const el = await respond({ ...elsa, category: 'campaign', frontmatter: { category: 'campaign', status: 'active' } });

    expect(el.querySelector('dl')?.textContent).toContain('läuft');
  });

  it('lässt eigene Werte und Listen ohne Eintrag stehen', async () => {
    const el = await respond({
      ...elsa, frontmatter: { category: 'npc', role: 'Wache', languages: ['Common', 'Elvish'], status: 'verschollen' },
    });
    const fields = el.querySelector('dl')?.textContent ?? '';

    expect(fields).toContain('Wache');
    expect(fields).toContain('Elvish');
    expect(fields).toContain('verschollen');
  });

  describe('Warnungen', () => {
    const fehltKind: Issue = {
      path: 'NPCs/Elsa Brandt.md', title: 'Elsa Brandt', severity: 'WARNING',
      message: 'Pflichtfeld kind fehlt (location)',
    };
    const kaputt: Issue = {
      path: 'NPCs/Elsa Brandt.md', title: 'Elsa Brandt', severity: 'ERROR',
      message: 'YAML ungültig in Zeile 3',
    };

    it('zeigt keinen Kasten ohne Warnungen', async () => {
      const el = await respond(elsa);

      expect(el.querySelector('.note-issues')).toBeNull();
    });

    it('zeigt die Meldung einer Warnung im Kasten über dem Text', async () => {
      const el = await respond({ ...elsa, issues: [fehltKind] });

      const box = el.querySelector('.note-issues');
      expect(box?.textContent).toContain('Pflichtfeld kind fehlt (location)');
      expect(box?.classList).not.toContain('has-errors');
      expect(box?.nextElementSibling?.classList).toContain('note-body');
    });

    it('zeigt jede Warnung als eigene Zeile, ohne Link auf die eigene Notiz', async () => {
      const el = await respond({ ...elsa, issues: [kaputt, fehltKind] });

      expect(el.querySelectorAll('.note-issues app-issue-line')).toHaveLength(2);
      const links = [...el.querySelectorAll<HTMLAnchorElement>('.note-issues a')].map(a => a.getAttribute('href'));
      expect(links).toEqual(['/issues']);
    });

    it('färbt den Kasten als Fehler, sobald ein Fehler dabei ist', async () => {
      const el = await respond({ ...elsa, issues: [kaputt, fehltKind] });

      expect(el.querySelector('.note-issues')?.classList).toContain('has-errors');
    });

    it('stürzt nicht ab, wenn eine alte Antwort noch kein Feld issues hat', async () => {
      const { issues, ...ohneIssues } = elsa;
      const el = await respond(ohneIssues as NoteDetailDto);

      expect(el.querySelector('h1')?.textContent).toContain('Elsa Brandt');
      expect(el.querySelector('.note-issues')).toBeNull();
    });
  });
});
