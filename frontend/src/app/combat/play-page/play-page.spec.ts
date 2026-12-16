import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { NEVER } from 'rxjs';
import { StompConnection } from '../../shared/stomp-connections';
import { PlayerView } from '../combat.model';
import { PlayPage } from './play-page';

describe('PlayPage', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [PlayPage],
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: StompConnection, useValue: { connected: signal(true), watch: () => NEVER } },
      ],
    });
  });

  async function render(view: PlayerView) {
    const fixture = TestBed.createComponent(PlayPage);
    TestBed.tick();
    TestBed.inject(HttpTestingController).expectOne('/api/combat/players').flush(view);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('zeigt Gegner mit Statuswort statt Zahlen', async () => {
    const el = await render({
      round: 2, version: 5,
      combatants: [{ id: '1', name: 'Goblin', side: 'ENEMY', active: true, status: 'SCHWER_VERLETZT', conditions: [] }],
    });

    expect(el.textContent).toContain('Runde 2');
    expect(el.textContent).toContain('Schwer verletzt');
    expect(el.textContent).not.toContain('TP');
  });

  it('zeigt ohne Kampf einen Hinweis', async () => {
    const el = await render({ round: 0, version: 0, combatants: [] });

    expect(el.textContent).toContain('Gerade kein Kampf');
  });
});
