import { httpResource } from "@angular/common/http";
import { Component, input, inject, computed, effect } from "@angular/core";
import { toSignal, takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { MatButtonModule } from "@angular/material/button";
import { MatButtonToggleModule } from "@angular/material/button-toggle";
import { MatFormFieldModule } from "@angular/material/form-field";
import { MatIconModule } from "@angular/material/icon";
import { MatInputModule } from "@angular/material/input";
import { MatProgressBarModule } from "@angular/material/progress-bar";
import { MatSelectModule } from "@angular/material/select";
import { RouterLink, Router, ActivatedRoute } from "@angular/router";
import { MatTableModule } from "@angular/material/table"
import { MatSortModule, Sort } from "@angular/material/sort";
import { noteUrl } from "../../notes/note-path-matcher";
import { VaultEvents } from "../../shared/vault-events";
import { AreaCell } from "../area-cell/area-cell";
import { AreaStore } from "../area-store";
import { rawValues, cellText, matchesFilter, compareCells } from "../area-values";
import { AreaRow } from "../area.model";
import { Title } from "@angular/platform-browser";

export type SortState = { field: string; direction: 'asc' | 'desc' } | null;

@Component({
  selector: 'app-area-page',
  imports: [MatTableModule, MatSortModule, MatFormFieldModule, MatInputModule, MatSelectModule,
    MatButtonToggleModule, MatButtonModule, MatIconModule, MatProgressBarModule, RouterLink, AreaCell],
  templateUrl: './area-page.html',
  styleUrl: './area-page.scss',
})
export class AreaPage {
  key = input.required<string>();

  private router = inject(Router);
  private route = inject(ActivatedRoute);
  protected store = inject(AreaStore);
  protected noteUrl = noteUrl;

  /** Der ganze Zustand der Seite steht in der Adresse. */
  private params = toSignal(this.route.queryParamMap, { initialValue: this.route.snapshot.queryParamMap });

  area = computed(() => this.store.list().find(a => a.key === this.key()));
  notFound = computed(() => this.store.areas.hasValue() && !this.area());

  rows = httpResource<AreaRow[]>(() => `/api/areas/${encodeURIComponent(this.key())}/rows`, { defaultValue: [] });
  private all = computed(() => (this.rows.hasValue() ? this.rows.value() : []));

  columns = computed(() => this.area()?.columns ?? []);
  displayedColumns = computed(() => ['title', ...this.columns().map(c => c.field)]);
  filterColumns = computed(() => this.columns().filter(c => c.filterable));

  q = computed(() => this.params().get('q') ?? '');
  sort = computed<SortState>(() => {
    const raw = this.params().get('sort');
    if (!raw) return null;
    return raw.startsWith('-') ? { field: raw.slice(1), direction: 'desc' } : { field: raw, direction: 'asc' };
  });
  filters = computed(() => {
    const result: Record<string, string> = {};
    for (const c of this.filterColumns()) {
      const v = this.params().get(c.field);
      if (v !== null) result[c.field] = v;
    }
    return result;
  });
  hasFilters = computed(() => !!this.q() || Object.keys(this.filters()).length > 0);

  /** Auswahlwerte je Filter, aus allen Zeilen, damit man aus einem Filter wieder herauskommt. */
  options = computed(() => {
    const category = this.area()?.category ?? '';
    const result: Record<string, { value: string; label: string }[]> = {};
    for (const c of this.filterColumns().filter(c => c.type !== 'BOOLEAN')) {
      const values = new Set(this.all().flatMap(r => rawValues(r.values[c.field])));
      result[c.field] = [...values]
        .map(value => ({ value, label: cellText(value, c, category) }))
        .sort((a, b) => a.label.localeCompare(b.label, 'de', { numeric: true }));
    }
    return result;
  });

  filtered = computed(() => {
    const q = this.q().trim().toLowerCase();
    const filters = this.filters();
    const byField = new Map(this.columns().map(c => [c.field, c]));
    return this.all().filter(row =>
      (!q || row.title.toLowerCase().includes(q)) &&
      Object.entries(filters).every(([field, f]) => matchesFilter(row.values[field], byField.get(field)!, f)));
  });

  sorted = computed(() => {
    const sort = this.sort();
    const rows = [...this.filtered()];
    if (!sort) return rows;
    const factor = sort.direction === 'asc' ? 1 : -1;
    const column = this.columns().find(c => c.field === sort.field);
    const category = this.area()?.category ?? '';
    return rows.sort((a, b) => factor * (column
      ? compareCells(a.values[sort.field], b.values[sort.field], column, category)
      : a.title.localeCompare(b.title, 'de')));
  });

  private title = inject(Title);

  constructor() {
    inject(VaultEvents).changes$.pipe(takeUntilDestroyed()).subscribe(() => this.rows.reload());

    effect(() => {
      const area = this.area();
      if (area) this.title.setTitle(`${area.label} – Vault Keeper`);
    });
  }

  setParam(name: string, value: string | null, replaceUrl = false) {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { [name]: value || null },
      queryParamsHandling: 'merge',
      replaceUrl,
    });
  }

  onSort(event: Sort) {
    this.setParam('sort', event.direction ? (event.direction === 'desc' ? '-' : '') + event.active : null);
  }

  resetFilters() {
    const sort = this.params().get('sort');
    this.router.navigate([], { relativeTo: this.route, queryParams: sort ? { sort } : {} });
  }
}
