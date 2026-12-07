const FIELD_LABELS: Record<string, string> = {
  species: 'Volk',
  gender: 'Geschlecht',
  role: 'Rolle',
  status: 'Status',
  attitude: 'Haltung',
  location: 'Ort',
  locations: 'Orte',
  faction: 'Fraktion',
  npcs: 'NPCs',
  leader: 'Anführer',
  headquarters: 'Hauptquartier',
  parent: 'Teil von',
  kind: 'Art',
  size: 'Größe',
  creature_type: 'Kreaturtyp',
  owner: 'Besitzer',
  domain: 'Domäne',
  number: 'Nummer',
  played_on: 'Gespielt am',
  statblock: 'Werteblock',
  ac: 'RK',
  hp: 'TP',
  cr: 'HG',
};

export function fieldLabel(key: string): string {
  return FIELD_LABELS[key] ?? key;
}
