export const CATEGORIES = [
  { key: 'npc',      label: 'NPC',        icon: 'person' },
  { key: 'location', label: 'Ort',        icon: 'castle' },
  { key: 'faction',  label: 'Fraktion',   icon: 'groups' },
  { key: 'monster',  label: 'Monster',    icon: 'pets' },
  { key: 'item',     label: 'Gegenstand', icon: 'swords' },
  { key: 'session',  label: 'Sitzung',    icon: 'auto_stories' },
] as const;

export function categoryLabel(key: string | null | undefined): string {
  return CATEGORIES.find(c => c.key === key)?.label ?? key ?? '';
}

export function categoryIcon(key: string | null | undefined): string {
  return CATEGORIES.find(c => c.key === key)?.icon ?? 'description';
}
