import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { NotePreview } from './note-preview';
import { NoteDetail } from '../../notes/note.model';

const URL = '/api/notes/NPCs/Elsa%20Brandt.md';

const ELSA: NoteDetail = {
  path: 'NPCs/Elsa Brandt.md', title: 'Elsa Brandt', category: 'npc',
  frontmatter: { category: 'npc', role: 'Hauptfrau' }, tags: [],
  html: '<p>Lebt in <a href="/notes/Orte/Dornbach">Dornbach</a> und kennt '
      + '<a href="/notes/NPCs/Harbin%20Oster">Harbin</a>.</p>',
  links: [], backlinks: [{ path: 'NPCs/Harbin Oster.md', title: 'Harbin Oster' }],
  embeds: [], toc: [{ level: 2, text: 'A', id: 'a' }, { level: 2, text: 'B', id: 'b' }], issues: [],
};

describe('NotePreview', () => {
  let fixture: ComponentFixture<NotePreview>;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [NotePreview],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(NotePreview);
    fixture.componentRef.setInput('path', 'NPCs/Elsa Brandt.md');
  });

  afterEach(() => httpMock.verify());

  async function load(note: NoteDetail = ELSA) {
    TestBed.tick();
    httpMock.expectOne(URL).flush(note);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('zeigt einen Ladebalken, solange die Notiz lädt', async () => {
    // whenStable() würde auf die offene Anfrage warten
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('mat-progress-bar')).not.toBeNull();
    httpMock.expectOne(URL).flush(ELSA);
  });

  it('zeigt Titel, Link auf die ganze Notiz und die Notiz in kompakter Form', async () => {
    const el = await load();

    expect(el.querySelector('header h2')?.textContent).toBe('Elsa Brandt');
    const ganze = [...el.querySelectorAll('header a')].find(a => a.textContent?.includes('Ganze Notiz'));
    expect(ganze?.getAttribute('href')).toBe('/notes/NPCs/Elsa%20Brandt');
    expect(el.querySelector('app-note-view')?.classList).toContain('compact');
    expect(el.textContent).not.toContain('Verweise auf diese Notiz');
  });

  it('meldet das Schließen über den Knopf', async () => {
    let closed = 0;
    fixture.componentInstance.closed.subscribe(() => closed++);
    const el = await load();

    el.querySelector<HTMLButtonElement>('button[aria-label="Vorschau schließen"]')!.click();

    expect(closed).toBe(1);
  });

  it('meldet einen Wikilink als Pfad der verlinkten Notiz', async () => {
    const opened: string[] = [];
    fixture.componentInstance.open.subscribe(path => opened.push(path));
    const el = await load();

    el.querySelector<HTMLAnchorElement>('a[href="/notes/Orte/Dornbach"]')!.click();
    el.querySelector<HTMLAnchorElement>('a[href="/notes/NPCs/Harbin%20Oster"]')!.click();

    expect(opened).toEqual(['Orte/Dornbach.md', 'NPCs/Harbin Oster.md']);
  });

  it('lädt eine andere Notiz, wenn sich der Pfad ändert', async () => {
    await load();

    fixture.componentRef.setInput('path', 'Orte/Dornbach.md');
    TestBed.tick();
    httpMock.expectOne('/api/notes/Orte/Dornbach.md').flush({ ...ELSA, path: 'Orte/Dornbach.md', title: 'Dornbach' });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('header h2')?.textContent).toBe('Dornbach');
  });

  it('zeigt einen Fehler, wenn die Notiz nicht lädt', async () => {
    TestBed.tick();
    httpMock.expectOne(URL).flush('weg', { status: 404, statusText: 'Not Found' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Die Notiz konnte nicht geladen werden');
  });
});
