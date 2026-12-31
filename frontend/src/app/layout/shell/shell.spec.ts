import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Shell } from './shell';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { NEVER, Subject } from 'rxjs';
import { VaultEvents, VaultChange } from '../../shared/vault-events';
import { StompConnection } from '../../shared/stomp-connections';
import { IssueStore } from '../../issues/issue-store';
import { AreaStore } from '../../areas/area-store';

describe('Shell', () => {
  let httpMock: HttpTestingController;
  const connected = signal(true);
  const issueErrors = signal(0);
  const issueWarnings = signal(0);


  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Shell],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
      { provide: VaultEvents, useValue: { changes$: new Subject<VaultChange>(), connected } },
      { provide: StompConnection, useValue: { connected: signal(false), watch: () => NEVER, reconnect: async () => { } } },
      { provide: IssueStore, useValue: { errors: issueErrors, warnings: issueWarnings } },
      {
        provide: AreaStore, useValue: {
          areas: { isLoading: () => false },
          list: signal([]),
          byGroup: signal([{
            group: 'WORLD', label: 'Welt',
            areas: [{ key: 'npcs', group: 'WORLD', label: 'NPCs', icon: 'person', category: 'npc', columns: [], count: 7 }]
          }]),
        }
      },],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
    connected.set(true);
    issueErrors.set(0);
    issueWarnings.set(0);
  });

  afterEach(() => httpMock.verify());

  it('zeigt keinen Status, wenn das Backend antwortet', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('footer').textContent).not.toContain('Backend');
  });

  it('zeigt einen Hinweis, wenn das Backend nicht erreichbar ist', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health')
      .flush('Fehler', { status: 500, statusText: 'Server Error' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Backend nicht erreichbar');
  });

  it('zeigt Name und Version', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Test 1');
  });

  it('zeigt nur den Status, wenn die Info nicht abrufbar ist', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush('Fehler', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('footer').textContent.trim()).toBe('');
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

  it('zeigt die Zahl der Warnungen am Knopf', async () => {
    issueErrors.set(1);
    issueWarnings.set(2);
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();

    const badge = fixture.nativeElement.querySelector('a[href="/issues"] .mat-badge-content');
    expect(badge.textContent.trim()).toBe('3');
  });

  it('versteckt die Zahl, wenn der Vault sauber ist', async () => {
    const fixture = TestBed.createComponent(Shell);
    httpMock.expectOne('/actuator/health').flush({ status: 'UP' });
    httpMock.expectOne('/api/info').flush({ name: 'Test', version: '1' });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('a[href="/issues"]').classList).toContain('mat-badge-hidden');
  });
});
