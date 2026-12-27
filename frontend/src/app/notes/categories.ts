/** Kategorien laut Konvention im README des Demo-Vaults, gruppiert wie dort die Feldtabellen. */
export const CATEGORIES = [
  { key: 'campaign',  label: 'Kampagne',         icon: 'flag',              group: 'Kampagnen' },
  { key: 'session',   label: 'Sitzung',          icon: 'auto_stories',      group: 'Kampagnen' },
  { key: 'pc',        label: 'Spielercharakter', icon: 'person_pin',        group: 'Kampagnen' },
  { key: 'adventure', label: 'Abenteuer',        icon: 'map',               group: 'Abenteuer' },
  { key: 'chapter',   label: 'Kapitel',          icon: 'menu_book',         group: 'Abenteuer' },
  { key: 'section',   label: 'Abschnitt',        icon: 'article',           group: 'Abenteuer' },
  { key: 'npc',       label: 'NPC',              icon: 'person',            group: 'Welt' },
  { key: 'location',  label: 'Ort',              icon: 'castle',            group: 'Welt' },
  { key: 'faction',   label: 'Fraktion',         icon: 'groups',            group: 'Welt' },
  { key: 'deity',     label: 'Gottheit',         icon: 'light_mode',        group: 'Welt' },
  { key: 'monster',   label: 'Monster',          icon: 'pets',              group: 'Kompendium' },
  { key: 'item',      label: 'Gegenstand',       icon: 'swords',            group: 'Kompendium' },
  { key: 'reward',    label: 'Belohnung',        icon: 'workspace_premium', group: 'Kompendium' },
  { key: 'spell',     label: 'Zauber',           icon: 'auto_fix_high',     group: 'Kompendium' },
  { key: 'rule',      label: 'Regel',            icon: 'gavel',             group: 'Kompendium' },
  { key: 'hazard',    label: 'Gefahr',           icon: 'warning',           group: 'Kompendium' },
  { key: 'class',     label: 'Klasse',           icon: 'school',            group: 'Kompendium' },
  { key: 'subclass',  label: 'Unterklasse',      icon: 'school',            group: 'Kompendium' },
] as const;

export type Category = (typeof CATEGORIES)[number];

/** Die Kategorien je Gruppe, in der Reihenfolge von {@link CATEGORIES}. */
export const CATEGORY_GROUPS: { name: string; categories: Category[] }[] =
  [...new Set(CATEGORIES.map(c => c.group))]
    .map(name => ({ name, categories: CATEGORIES.filter(c => c.group === name) }));

export function categoryLabel(key: string | null | undefined): string {
  return CATEGORIES.find(c => c.key === key)?.label ?? key ?? '';
}

export function categoryIcon(key: string | null | undefined): string {
  return CATEGORIES.find(c => c.key === key)?.icon ?? 'description';
}
