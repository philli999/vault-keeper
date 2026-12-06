export const CATEGORIES = [
  { key: 'npc', label: 'NPC' },
  { key: 'location', label: 'Ort' },
  { key: 'faction', label: 'Fraktion' },
  { key: 'monster', label: 'Monster' },
  { key: 'item', label: 'Gegenstand' },
  { key: 'session', label: 'Sitzung' },
] as const;

export function categoryLabel(key: string | null | undefined): string {
  return CATEGORIES.find(c => c.key === key)?.label ?? key ?? '';
}
