import { CATEGORIES, CATEGORY_GROUPS, categoryIcon, categoryLabel } from './categories';

describe('categories', () => {
  it('kennt alle Kategorien der Konvention', () => {
    expect(CATEGORIES.map(c => c.key)).toEqual([
      'campaign', 'session', 'pc', 'adventure', 'chapter', 'section',
      'npc', 'location', 'faction', 'deity',
      'monster', 'item', 'reward', 'spell', 'rule', 'hazard', 'class', 'subclass',
    ]);
  });

  it('gruppiert sie wie die Feldtabellen im README', () => {
    expect(CATEGORY_GROUPS.map(g => g.name)).toEqual(['Kampagnen', 'Abenteuer', 'Welt', 'Kompendium']);
    expect(CATEGORY_GROUPS.flatMap(g => g.categories)).toEqual([...CATEGORIES]);
  });

  it('liefert Beschriftung und Icon, für Unbekanntes den Schlüssel', () => {
    expect(categoryLabel('pc')).toBe('Spielercharakter');
    expect(categoryLabel('drache')).toBe('drache');
    expect(categoryIcon(null)).toBe('description');
  });
});
