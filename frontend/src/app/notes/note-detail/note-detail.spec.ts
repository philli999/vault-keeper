import { TestBed, ComponentFixture } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { NoteDetail } from './note-detail';
import { NoteDetail as NoteDetailDto } from '../note.model';

const URL = '/api/notes/NPCs/Elsa%20Brandt.md';

const elsa: NoteDetailDto = {
  path: 'NPCs/Elsa Brandt.md',
  title: 'Elsa Brandt',
  category: 'npc',
  frontmatter: { category: 'npc', location: '[[Dornbach]]' },
  tags: [],
  html: '<p>Lebt in <a href="/notes/Orte/Dornbach.md">Dornbach</a>.</p>',
  links: [],
  backlinks: [{ path: 'NPCs/Harbin Oster.md', title: 'Harbin Oster' }],
};

describe('NoteDetail', () => {
  let fixture: ComponentFixture<NoteDetail>;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [NoteDetail],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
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

    expect(navigate).toHaveBeenCalledWith('/notes/Orte/Dornbach.md');
  });

  it('lässt den Abschnitt ohne Backlinks weg', async () => {
    const el = await respond({ ...elsa, backlinks: [] });

    expect(el.textContent).not.toContain('Verweise auf diese Notiz');
  });
});
