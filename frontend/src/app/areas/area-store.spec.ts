import { ApplicationRef, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Subject } from 'rxjs';
import { AreaStore } from './area-store';
import { Area } from './area.model';
import { VaultChange, VaultEvents } from '../shared/vault-events';

function area(key: string, group: Area['group']): Area {
  return { key, group, label: key, icon: 'pets', category: key, columns: [], count: 0 };
}

describe('AreaStore', () => {
  let store: AreaStore;
  let httpMock: HttpTestingController;
  let changes: Subject<VaultChange>;

  beforeEach(() => {
    changes = new Subject<VaultChange>();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: VaultEvents, useValue: { changes$: changes, connected: signal(false) } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    store = TestBed.inject(AreaStore);
  });

  afterEach(() => httpMock.verify());

  async function flush(areas: Area[]) {
    TestBed.tick();
    httpMock.expectOne('/api/areas').flush(areas);
    await TestBed.inject(ApplicationRef).whenStable();
  }

  it('gruppiert in der festen Reihenfolge und lässt leere Gruppen weg', async () => {
    await flush([area('npcs', 'WORLD'), area('monsters', 'COMPENDIUM'), area('spells', 'COMPENDIUM')]);

    expect(store.byGroup().map(g => g.label)).toEqual(['Kompendium', 'Welt']);
    expect(store.byGroup()[0].areas.map(a => a.key)).toEqual(['monsters', 'spells']);
  });

  it('liefert eine leere Liste, wenn die Anfrage scheitert', async () => {
    TestBed.tick();
    httpMock.expectOne('/api/areas').flush('kaputt', { status: 500, statusText: 'Server Error' });
    await TestBed.inject(ApplicationRef).whenStable();

    expect(store.list()).toEqual([]);
    expect(store.byGroup()).toEqual([]);
  });

  it('lädt neu, wenn sich der Vault ändert', async () => {
    await flush([]);

    changes.next({ upserted: [], removed: [], full: true });
    await flush([area('npcs', 'WORLD')]);

    expect(store.list()).toHaveLength(1);
  });
});
