import { computed, Injectable, inject } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { VaultEvents } from '../shared/vault-events';
import { Issue } from './issue.model';

@Injectable({ providedIn: 'root' })
export class IssueStore {
  /** Alle Warnungen, vom Backend schon sortiert: Fehler zuerst, dann nach Pfad. */
  readonly issues = httpResource<Issue[]>(() => '/api/issues', { defaultValue: [] });

  /** Die Liste ohne Fehlerzustand: Schlägt die Anfrage fehl, ist sie leer. */
  readonly list = computed(() => (this.issues.hasValue() ? this.issues.value() : []));

  readonly errors = computed(() => this.list().filter(i => i.severity === 'ERROR').length);
  readonly warnings = computed(() => this.list().filter(i => i.severity === 'WARNING').length);
  readonly total = computed(() => this.list().length);

  constructor() {
    inject(VaultEvents).changes$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.issues.reload());
  }
}
