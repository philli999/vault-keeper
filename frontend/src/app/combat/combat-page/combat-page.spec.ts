import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { NEVER } from 'rxjs';
import { StompConnection } from '../../shared/stomp-connections';
import { Combat } from '../combat.model';
import { CombatPage } from './combat-page';

describe('CombatPage', () => {
  const publish = vi.fn();

  beforeEach(() => {
    publish.mockClear();
    TestBed.configureTestingModule({
      imports: [CombatPage],
      providers: [
        provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
        { provide: StompConnection, useValue: { connected: signal(true), watch: () => NEVER, publish } },
      ],
    });
  });

  it('zeigt den Kampf und schickt Befehle an den Server', async () => {
    const fixture = TestBed.createComponent(CombatPage);
    const httpMock = TestBed.inject(HttpTestingController);
    TestBed.tick();

    const combat: Combat = { combatants: [], round: 0, active: null, version: 1 };
    httpMock.expectOne('/api/combat').flush(combat);
    httpMock.match(r => r.url === '/api/notes').forEach(r => r.flush([])); // Monsterliste fürs Autocomplete
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Kampf vorbereiten');

    fixture.componentInstance.nextTurn();
    expect(publish).toHaveBeenCalledWith('/app/combat', { type: 'nextTurn' });
  });

  it('schickt Rückgängig an den Server', async () => {
  const fixture = TestBed.createComponent(CombatPage);
  const httpMock = TestBed.inject(HttpTestingController);
  TestBed.tick();
  httpMock.expectOne('/api/combat').flush({ combatants: [], round: 0, active: null, version: 1 });
  httpMock.match(r => r.url === '/api/notes').forEach(r => r.flush([]));
  await fixture.whenStable();

  document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'z', ctrlKey: true, bubbles: true }));

  expect(publish).toHaveBeenCalledWith('/app/combat/undo', {});
});
});
