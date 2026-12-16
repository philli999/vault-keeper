import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Shell } from './shell';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { NEVER, Subject } from 'rxjs';
import { VaultEvents, VaultChange } from '../../shared/vault-events';
import { StompConnection } from '../../shared/stomp-connections';

describe('Shell', () => {
  let httpMock: HttpTestingController;
  const connected = signal(true);


  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Shell],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
      { provide: VaultEvents, useValue: { changes$: new Subject<VaultChange>(), connected } }, 
      { provide: StompConnection, useValue: { connected: signal(false), watch: () => NEVER, reconnect: async () => { } } },],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
    connected.set(true);
  });

  afterEach(() => httpMock.verify());

  it('zeigt den Status, wenn das Backend antwortet', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Backend: UP');
  });

  it('zeigt einen Hinweis, wenn das Backend nicht erreichbar ist', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health')
      .flush('Fehler', { status: 500, statusText: 'Server Error' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Backend: nicht erreichbar');
  });

  it('zeigt den Projektname und die Version korrekt an', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Projekt Name: Test, Version: 1');
  });

  it('zeigt einen Fehler an, wenn die Info nicht abrufbar ist', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush('Fehler', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Projektinfo konnte nicht geladen werden');
  });

  it('zeigt an, wenn die Live-Verbindung fehlt', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });

    connected.set(false);
    await fixture.whenStable();

    const icon = fixture.nativeElement.querySelector('.live-status');
    expect(icon.textContent).toContain('sync_problem');
    expect(icon.classList).toContain('offline');
  });
});

