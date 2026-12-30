import { Component, computed, inject } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { AreaStore } from '../../areas/area-store';
import { AreaRow, LinkValue } from '../../areas/area.model';
import { IssueStore } from '../../issues/issue-store';
import { noteUrl } from '../../notes/note-path-matcher';
import { valueLabel } from '../../notes/value-labels';
import { VaultEvents } from '../../shared/vault-events';

/** Laufende Kampagnen zuerst, dann pausierte, dann der Rest. */
const STATUS_ORDER: Record<string, number> = { active: 0, paused: 1 };

@Component({
  imports: [RouterLink, MatButtonModule, MatCardModule, MatIconModule, MatListModule,
    MatProgressBarModule, MatTooltipModule],
  selector: 'app-home-page',
  styleUrl: './home-page.scss',
  templateUrl: './home-page.html',
})
export class HomePage {
  protected store = inject(AreaStore);
  protected issues = inject(IssueStore);
  protected noteUrl = noteUrl;

  campaigns = httpResource<AreaRow[]>(() => '/api/areas/campaigns/rows', { defaultValue: [] });

  sortedCampaigns = computed(() => {
    const rows = this.campaigns.hasValue() ? this.campaigns.value() : [];
    return [...rows].sort((a, b) => rank(a) - rank(b) || a.title.localeCompare(b.title, 'de'));
  });

  /** Kompendium, Welt und Bibliothek. Die Kampagnen stehen schon oben als Karten. */
  groups = computed(() => this.store.byGroup().filter(g => g.group !== 'CAMPAIGNS'));

  constructor() {
    inject(VaultEvents).changes$.pipe(takeUntilDestroyed()).subscribe(() => this.campaigns.reload());
  }

  status(row: AreaRow): string | null {
    const value = row.values['status'];
    return typeof value === 'string' ? valueLabel('status', value, 'campaign') : null;
  }

  module(row: AreaRow): LinkValue | null {
    return (row.values['module'] as LinkValue | undefined) ?? null;
  }
}

function rank(row: AreaRow): number {
  return STATUS_ORDER[String(row.values['status'] ?? '').toLowerCase()] ?? 2;
}
