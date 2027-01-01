/**
 * Deutsche Anzeige für die festen Codes der Konvention (Sprachregel E2).
 * Die Frontmatter behält die englischen Codes, übersetzt wird nur beim Anzeigen.
 *
 * Schlüssel sind entweder "feld" oder "kategorie.feld". Der zweite gewinnt, weil derselbe Code
 * je nach Kategorie etwas anderes heißt: status: active ist bei einer Kampagne "läuft",
 * bei einem Charakter "spielt mit".
 */

const LOCATION_KIND: Record<string, string> = {
  world: 'Welt',
  plane: 'Ebene',
  region: 'Region',
  city: 'Großstadt',
  town: 'Stadt',
  village: 'Dorf',
  district: 'Viertel',
  tavern: 'Taverne',
  inn: 'Gasthaus',
  shop: 'Laden',
  market: 'Markt',
  temple: 'Tempel',
  estate: 'Anwesen',
  building: 'Gebäude',
  fortress: 'Festung',
  landmark: 'Wahrzeichen',
  dungeon: 'Dungeon',
  camp: 'Lager',
  farm: 'Hof',
  mine: 'Mine',
  forest: 'Wald',
};

const RARITY: Record<string, string> = {
  common: 'gewöhnlich',
  uncommon: 'ungewöhnlich',
  rare: 'selten',
  'very rare': 'sehr selten',
  legendary: 'legendär',
  artifact: 'Artefakt',
};

const VALUE_LABELS: Record<string, Record<string, string>> = {
  // Kampagnen
  'campaign.status': { active: 'läuft', paused: 'pausiert', finished: 'abgeschlossen' },
  'session.status': { planned: 'geplant', played: 'gespielt', postponed: 'verschoben', cancelled: 'abgesagt' },
  'pc.status': { active: 'spielt mit', retired: 'ausgestiegen', dead: 'tot' },

  // Welt
  'npc.status': { alive: 'lebt', dead: 'tot', unknown: 'unbekannt' },
  gender: { female: 'weiblich', male: 'männlich', other: 'divers' },
  attitude: { friendly: 'freundlich', neutral: 'neutral', hostile: 'feindselig' },
  alignment: {
    'lawful good': 'rechtschaffen gut',
    'neutral good': 'neutral gut',
    'chaotic good': 'chaotisch gut',
    'lawful neutral': 'rechtschaffen neutral',
    neutral: 'neutral',
    'true neutral': 'neutral',
    'chaotic neutral': 'chaotisch neutral',
    'lawful evil': 'rechtschaffen böse',
    'neutral evil': 'neutral böse',
    'chaotic evil': 'chaotisch böse',
    unaligned: 'gesinnungslos',
    any: 'beliebig',
  },
  'location.kind': LOCATION_KIND,
  'section.kind': LOCATION_KIND, // Abschnitte, die selbst ein Ort sind (E27)

  // Kompendium
  type: {
    aberration: 'Aberration',
    beast: 'Tier',
    celestial: 'Himmlisches Wesen',
    construct: 'Konstrukt',
    dragon: 'Drache',
    elemental: 'Elementar',
    fey: 'Feenwesen',
    fiend: 'Unhold',
    giant: 'Riese',
    humanoid: 'Humanoider',
    monstrosity: 'Monstrosität',
    ooze: 'Schlick',
    plant: 'Pflanze',
    undead: 'Untoter',
  },
  size: {
    tiny: 'winzig',
    small: 'klein',
    medium: 'mittelgroß',
    large: 'groß',
    huge: 'riesig',
    gargantuan: 'gigantisch',
  },
  school: {
    abjuration: 'Bannmagie',
    conjuration: 'Beschwörung',
    divination: 'Erkenntnismagie',
    enchantment: 'Verzauberung',
    evocation: 'Hervorrufung',
    illusion: 'Illusion',
    necromancy: 'Nekromantie',
    transmutation: 'Verwandlung',
  },
  'item.kind': {
    weapon: 'Waffe',
    armor: 'Rüstung',
    shield: 'Schild',
    ammunition: 'Munition',
    potion: 'Trank',
    ring: 'Ring',
    rod: 'Zepter',
    staff: 'Stab',
    wand: 'Zauberstab',
    scroll: 'Schriftrolle',
    wondrous: 'wundersamer Gegenstand',
    tool: 'Werkzeug',
    gear: 'Ausrüstung',
  },
  'reward.kind': { boon: 'Gabe', charm: 'Talisman', blessing: 'Segen', pact: 'Pakt', other: 'Sonstiges' },
  rarity: RARITY,
  'spell.level': { '0': 'Zaubertrick' },
};

/**
 * Der deutsche Text zu einem Code. Sucht zuerst unter "kategorie.feld", dann unter "feld".
 * Groß- und Kleinschreibung spielt keine Rolle (alte Notizen haben noch "Rare").
 * Ohne Eintrag kommt der Wert unverändert zurück, damit eigene Werte sichtbar bleiben.
 */
export function valueLabel(field: string, value: string, category?: string | null): string {
  const code = value.trim().toLowerCase();
  const table = (category ? VALUE_LABELS[`${category}.${field}`] : undefined) ?? VALUE_LABELS[field];
  return table?.[code] ?? value;
}
