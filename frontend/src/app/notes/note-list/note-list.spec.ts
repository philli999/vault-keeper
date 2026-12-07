import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { NoteList } from './note-list';
import { NoteSummary } from '../note.model';

describe('NoteList', () => {
  let fixture: ComponentFixture<NoteList>;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [NoteList],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(NoteList);
  });

  afterEach(() => httpMock.verify());

  it('zeigt die geladenen Notizen', async () => {
    const notes: NoteSummary[] = [
  { path: 'NPCs/Elsa Brandt.md', title: 'Elsa Brandt', category: 'npc', tags: ['stadtwache'] },
  { path: 'Orte/Dornbach.md', title: 'Dornbach', category: 'location', tags: [] },
];

    TestBed.tick();
    httpMock.expectOne('/api/notes').flush(notes);
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain("Elsa Brandt");
  });
});
