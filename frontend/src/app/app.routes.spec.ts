import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { NoteDetail } from './notes/note-detail/note-detail';

describe('Routing', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
  });

  it('öffnet die Detailansicht für einen Pfad mit Schrägstrich', async () => {
    const harness = await RouterTestingHarness.create();

    const detail = await harness.navigateByUrl('/notes/NPCs/Elsa%20Brandt.md', NoteDetail);

    expect(detail.path()).toBe('NPCs/Elsa Brandt.md');
  });
});
