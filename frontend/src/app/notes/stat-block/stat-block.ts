import { Component, computed, input } from '@angular/core';

const STATS = [
  { key: 'ac', label: 'Rüstungsklasse', short: 'RK' },
  { key: 'hp', label: 'Trefferpunkte', short: 'TP' },
  { key: 'cr', label: 'Herausforderungsgrad', short: 'HG' },
] as const;

export const STAT_KEYS: ReadonlySet<string> = new Set(STATS.map(s => s.key));

@Component({
  selector: 'app-stat-block',
  templateUrl: './stat-block.html',
  styleUrl: './stat-block.scss',
})
export class StatBlock {
  frontmatter = input.required<Record<string, unknown>>();

  stats = computed(() =>
    STATS
      .map(s => ({ ...s, value: this.frontmatter()[s.key] }))
      .filter(s => s.value != null && s.value !== ''),
  );
}
