import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { SearchPage } from './search-page';
import { SearchHit } from '../../notes/note.model';
import { signal } from '@angular/core';
import { Subject } from 'rxjs';
import { VaultEvents, VaultChange } from '../../shared/vault-events';

const hits: SearchHit[] = [
  { path: 'Orte/Alte Mühle.md', title: 'Alte Mühle', category: 'location',
    snippet: 'Die alte «Mühle» am Fluss' },
];

describe('SearchPage', () => {
  let fixture: ComponentFixture<SearchPage>;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [SearchPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(), { provide: VaultEvents, useValue: { changes$: new Subject<VaultChange>(), connected: signal(false) } },],
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(SearchPage);
  });

  afterEach(() => httpMock.verify());

  function search(q: string): TestRequest {
    fixture.componentRef.setInput('q', q);
    TestBed.tick();
    return httpMock.expectOne(r => r.url === '/api/search' && r.params.get('q') === q);
  }

  it('bittet um mehr Zeichen und sucht nicht, wenn q fehlt', async () => {
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Gib mindestens 2 Zeichen ein');
  });

  it('sucht nicht bei nur einem Zeichen', async () => {
    fixture.componentRef.setInput('q', 'a');
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Gib mindestens 2 Zeichen ein');
  });

  it('zeigt Treffer und hebt die Fundstelle hervor', async () => {
    search('Mühle').flush(hits);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;

    expect(el.textContent).toContain('Alte Mühle');
    expect(el.querySelector('mark')?.textContent).toBe('Mühle');
    expect(el.textContent).not.toContain('«');
  });

  it('zeigt einen Hinweis, wenn nichts gefunden wird', async () => {
    search('xyzxyz').flush([]);
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Keine Treffer für „xyzxyz“');
  });

  it('zeigt einen Fehler, wenn die Suche scheitert', async () => {
    search('Mühle').flush('Fehler', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Die Suche ist fehlgeschlagen');
  });
});
