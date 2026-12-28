import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { IssueStore } from '../issue-store';
import { Issue } from '../issue.model';
import { noteUrl } from '../../notes/note-path-matcher';
import { IssueLine } from '../issue-line/issue-line';

export type SeverityFilter = 'all' | 'ERROR' | 'WARNING';

export interface IssueGroup {
  name: string;
  issues: Issue[];
}

/** Gruppe für Warnungen ohne Pfad, etwa doppelte Namen. */
export const WHOLE_VAULT = 'Ganzer Vault';

@Component({
  imports: [MatIconModule, MatButtonToggleModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, IssueLine],
  selector: 'app-issue-page',
  styleUrl: './issue-page.scss',
  templateUrl: './issue-page.html',
})
export class IssuePage {
  protected store = inject(IssueStore);
  protected noteUrl = noteUrl;

  severity = signal<SeverityFilter>('all');
  query = signal('');

  /** Nach Schwere und Suchtext gefiltert. Die Reihenfolge vom Backend bleibt erhalten. */
  filtered = computed(() => {
    const severity = this.severity();
    const q = this.query().trim().toLowerCase();
    return this.store.list().filter(issue =>
      (severity === 'all' || issue.severity === severity) &&
      (!q || (issue.path ?? '').toLowerCase().includes(q) || issue.message.toLowerCase().includes(q)));
  });

  /** Nach erstem Ordner gruppiert, Gruppen alphabetisch, "Ganzer Vault" am Ende. */
  groups = computed<IssueGroup[]>(() => {
    const byFolder = new Map<string, Issue[]>();
    for (const issue of this.filtered()) {
      const name = folderOf(issue.path);
      byFolder.set(name, [...(byFolder.get(name) ?? []), issue]);
    }
    return [...byFolder.entries()]
      .map(([name, issues]) => ({ name, issues }))
      .sort((a, b) =>
        a.name === WHOLE_VAULT ? 1 : b.name === WHOLE_VAULT ? -1 : a.name.localeCompare(b.name, 'de'));
  });
}

/** "Welt/Orte/Dornbach.md" → "Welt", "README.md" → "Vault-Wurzel", null → "Ganzer Vault". */
export function folderOf(path: string | null): string {
  if (path === null) return WHOLE_VAULT;
  const slash = path.indexOf('/');
  return slash < 0 ? 'Vault-Wurzel' : path.substring(0, slash);
}
