import { httpResource } from "@angular/common/http";
import { Component, input, inject, computed, effect, TemplateRef, viewChild } from "@angular/core";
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
import { challengeValue, compareChallenge } from "../challenge";
import { AreaRow } from "../area.model";
import { Title } from "@angular/platform-browser";
import { NotePreview } from "../note-preview/note-preview";
import { MatBottomSheet, MatBottomSheetModule, MatBottomSheetRef } from "@angular/material/bottom-sheet"
import { BreakpointObserver } from "@angular/cdk/layout";
import { map } from "rxjs";

export type SortState = { field: string; direction: 'asc' | 'desc' } | null;
export type PreviewLayout = 'side' | 'panel' | 'sheet';



@Component({
  selector: 'app-area-page',
  imports: [MatTableModule, MatSortModule, MatFormFieldModule, MatInputModule, MatSelectModule,
    MatButtonToggleModule, MatButtonModule, MatIconModule, MatProgressBarModule, MatBottomSheetModule, NotePreview, RouterLink, AreaCell],
  templateUrl: './area-page.html',
  styleUrl: './area-page.scss',
  host: { '(document:keydown)': 'onKey($event)' },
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
    for (const c of this.filterColumns().filter(c => c.type !== 'CHALLENGE')) {
      const v = this.params().get(c.field);
      if (v !== null) result[c.field] = v;
    }
    return result;
  });
  /** Herausforderungsgrad von–bis, in der Adresse als cr_min und cr_max. */
  ranges = computed(() => {
    const result: Record<string, { min: string | null; max: string | null }> = {};
    for (const c of this.filterColumns().filter(c => c.type === 'CHALLENGE')) {
      const min = this.params().get(`${c.field}_min`);
      const max = this.params().get(`${c.field}_max`);
      if (min !== null || max !== null) result[c.field] = { min, max };
    }
    return result;
  });

  hasFilters = computed(() =>
    !!this.q() || Object.keys(this.filters()).length > 0 || Object.keys(this.ranges()).length > 0);

  /** Listenfelder mit aktivem Filter: Notizen ohne dieses Feld fallen heraus, das sagt der leere Zustand. */
  listFilterLabels = computed(() =>
    this.filterColumns().filter(c => c.type === 'LIST' && this.filters()[c.field] !== undefined).map(c => c.label));

  /** Auswahlwerte je Filter, aus allen Zeilen, damit man aus einem Filter wieder herauskommt. */
  options = computed(() => {
    const category = this.area()?.category ?? '';
    const result: Record<string, { value: string; label: string }[]> = {};
    for (const c of this.filterColumns().filter(c => c.type !== 'BOOLEAN')) {
      const values = new Set(this.all().flatMap(r => rawValues(r.values[c.field])));
      result[c.field] = [...values]
        .map(value => ({ value, label: cellText(value, c, category) }))
        .sort((a, b) => c.type === 'CHALLENGE' ? compareChallenge(a.value, b.value)
          : c.type === 'NUMBER' ? Number(a.value) - Number(b.value)   // nach Wert, nicht nach "Zaubertrick"
          : a.label.localeCompare(b.label, 'de', { numeric: true }));
    }
    return result;
  });

  filtered = computed(() => {
    const q = this.q().trim().toLowerCase();
    const filters = this.filters();
    const byField = new Map(this.columns().map(c => [c.field, c]));
    const ranges = this.ranges();
    return this.all().filter(row =>
      (!q || row.title.toLowerCase().includes(q)) &&
      Object.entries(filters).every(([field, f]) => matchesFilter(row.values[field], byField.get(field)!, f)) &&
      Object.entries(ranges).every(([field, r]) => inRange(row.values[field], r.min, r.max)));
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

  private bottomSheet = inject(MatBottomSheet);
  private sheetRef: MatBottomSheetRef | null = null;
  private sheetTemplate = viewChild.required<TemplateRef<unknown>>('sheet');

  preview = computed(() => this.params().get('preview'));

  layout = toSignal(
    inject(BreakpointObserver).observe(['(min-width: 1280px)', '(max-width: 599.98px)']).pipe(
      map(s => s.breakpoints['(min-width: 1280px)'] ? 'side'
        : s.breakpoints['(max-width: 599.98px)'] ? 'sheet' : 'panel')),
    { initialValue: 'side' as PreviewLayout });

  constructor() {
    inject(VaultEvents).changes$.pipe(takeUntilDestroyed()).subscribe(() => this.rows.reload());

    effect(() => {
      const area = this.area();
      if (area) this.title.setTitle(`${area.label} – Vault Keeper`);
    });

    // Das Bottom Sheet kennt nur offen und zu: in beide Richtungen mit der Adresse abgleichen
    effect(() => {
      const open = this.layout() === 'sheet' && !!this.preview();
      if (open && !this.sheetRef) {
        this.sheetRef = this.bottomSheet.open(this.sheetTemplate());
        this.sheetRef.afterDismissed().subscribe(() => {
          this.sheetRef = null;
          if (this.preview()) this.setParam('preview', null);    // nach unten gewischt oder daneben geklickt
        });
      } else if (!open && this.sheetRef) {
        this.sheetRef.dismiss();                                 // Zurück-Knopf oder Fenster breiter gezogen
      }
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
    const keep: Record<string, string> = {};
    for (const name of ['sort', 'preview']) {
      const v = this.params().get(name);
      if (v) keep[name] = v;
    }
    this.router.navigate([], { relativeTo: this.route, queryParams: keep });
  }

  select(row: AreaRow, event?: MouseEvent) {
    if (event && (event.ctrlKey || event.metaKey || event.button !== 0)) return;   // neuer Tab bleibt möglich
    event?.preventDefault();
    event?.stopPropagation();
    if (this.preview() === row.path) {
      this.router.navigateByUrl(noteUrl(row.path));            // zweiter Klick: ganze Notiz
    } else {
      this.setParam('preview', row.path, true);
    }
  }

  onKey(event: KeyboardEvent) {
    if ((event.target as HTMLElement).closest('input, textarea, mat-select, [role="listbox"]')) return;
    const rows = this.sorted();
    const index = rows.findIndex(r => r.path === this.preview());
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      const step = event.key === 'ArrowDown' ? 1 : -1;
      const next = rows[Math.min(Math.max(index + step, 0), rows.length - 1)];
      if (next) this.setParam('preview', next.path, true);
    } else if (event.key === 'Enter' && index >= 0) {
      this.router.navigateByUrl(noteUrl(rows[index].path));
    } else if (event.key === 'Escape' && this.preview()) {
      this.setParam('preview', null);
    }
  }
}

/** Liegt ein Herausforderungsgrad im Bereich? Ohne Grenzen passt alles, mit Grenze fällt Unbekanntes heraus. */
function inRange(value: unknown, min: string | null, max: string | null): boolean {
  const v = challengeValue(value);
  if (Number.isNaN(v)) return false;
  return (min === null || v >= challengeValue(min)) && (max === null || v <= challengeValue(max));
}
