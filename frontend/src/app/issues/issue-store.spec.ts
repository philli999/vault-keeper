import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApplicationRef, signal } from '@angular/core';
import { Subject } from 'rxjs';
import { IssueStore } from './issue-store';
import { Issue } from './issue.model';
import { VaultChange, VaultEvents } from '../shared/vault-events';

describe('IssueStore', () => {
  let store: IssueStore;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: VaultEvents, useValue: { changes$: new Subject<VaultChange>(), connected: signal(false) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    store = TestBed.inject(IssueStore);
  });

  afterEach(() => httpMock.verify());

  it('zählt Fehler und Warnungen', async () => {
    const issues: Issue[] = [
      { path: 'a.md', title: 'a', severity: 'ERROR', message: 'x' },
      { path: 'b.md', title: 'b', severity: 'WARNING', message: 'y' },
      { path: null, title: null, severity: 'WARNING', message: 'z' },
    ];
    TestBed.tick();
    httpMock.expectOne('/api/issues').flush(issues);
    await TestBed.inject(ApplicationRef).whenStable();

    expect(store.errors()).toBe(1);
    expect(store.warnings()).toBe(2);
    expect(store.total()).toBe(3);
  });

  it('liefert 0 statt eines Fehlers, wenn die Anfrage scheitert', () => {
    TestBed.tick();
    httpMock.expectOne('/api/issues').flush('kaputt', { status: 500, statusText: 'Server Error' });
    TestBed.tick();

    expect(store.list()).toEqual([]);
    expect(store.total()).toBe(0);
  });

  it('ist für alle Komponenten dieselbe Instanz', () => {
    TestBed.tick();
    httpMock.expectOne('/api/issues').flush([]);

    expect(TestBed.inject(IssueStore)).toBe(store);
  });
});
