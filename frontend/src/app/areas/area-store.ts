import { httpResource } from "@angular/common/http";
import { Injectable, computed, inject } from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { VaultEvents } from "../shared/vault-events";
import { Area, GROUP_LABELS, AreaGroup } from "./area.model";

@Injectable({ providedIn: 'root' })
export class AreaStore {
  readonly areas = httpResource<Area[]>(() => '/api/areas', { defaultValue: [] });

  readonly list = computed(() => (this.areas.hasValue() ? this.areas.value() : []));

  /** Die Bereiche je Gruppe, in der Reihenfolge des Katalogs. */
  readonly byGroup = computed(() =>
    (Object.keys(GROUP_LABELS) as AreaGroup[])
      .map(group => ({ group, label: GROUP_LABELS[group], areas: this.list().filter(a => a.group === group) }))
      .filter(g => g.areas.length > 0));

  constructor() {
    inject(VaultEvents).changes$.pipe(takeUntilDestroyed()).subscribe(() => this.areas.reload());
  }
}
