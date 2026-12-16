import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { NEVER } from 'rxjs';
import { routes } from './app.routes';
import { LoginPage } from './auth/login-page/login-page';
import { NoteDetail } from './notes/note-detail/note-detail';
import { Auth } from './shared/auth';
import { StompConnection } from './shared/stomp-connections';
import { By } from '@angular/platform-browser';
import { Shell } from './layout/shell/shell';

describe('Routing', () => {
  const isDm = signal(true);

  beforeEach(() => {
    isDm.set(true);
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Auth, useValue: { isDm, me: signal(null), logout: async () => {} } },
        { provide: StompConnection, useValue: { connected: signal(false), watch: () => NEVER, publish: () => {}, reconnect: async () => {} } },
      ],
    });
  });

  it('öffnet die Detailansicht für einen Pfad mit Schrägstrich', async () => {
  const harness = await RouterTestingHarness.create();

  await harness.navigateByUrl('/notes/NPCs/Elsa%20Brandt', Shell);
  const detail = harness.fixture.debugElement
      .query(By.directive(NoteDetail)).componentInstance as NoteDetail;

  expect(detail.path()).toBe('NPCs/Elsa Brandt.md');
});

  it('leitet ohne Anmeldung zum Login', async () => {
    isDm.set(false);
    const harness = await RouterTestingHarness.create();

    await harness.navigateByUrl('/notes/NPCs/Elsa%20Brandt', LoginPage);
  });
});
