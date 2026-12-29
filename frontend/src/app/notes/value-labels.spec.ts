import { valueLabel } from './value-labels';

describe('valueLabel', () => {
  it('übersetzt einen Code ohne Kategorie', () => {
    expect(valueLabel('attitude', 'hostile')).toBe('feindselig');
  });

  it('übersetzt status je nach Kategorie', () => {
    expect(valueLabel('status', 'active', 'campaign')).toBe('läuft');
    expect(valueLabel('status', 'active', 'pc')).toBe('spielt mit');
    expect(valueLabel('status', 'dead', 'npc')).toBe('tot');
    expect(valueLabel('status', 'played', 'session')).toBe('gespielt');
  });

  it('lässt status ohne Kategorie unverändert', () => {
    expect(valueLabel('status', 'active')).toBe('active');
  });

  it('nimmt ohne Eintrag für die Kategorie die Tabelle des Felds', () => {
    expect(valueLabel('gender', 'female', 'npc')).toBe('weiblich');
  });

  it('übersetzt kind je nach Kategorie', () => {
    expect(valueLabel('kind', 'village', 'location')).toBe('Dorf');
    expect(valueLabel('kind', 'tavern', 'section')).toBe('Taverne');
    expect(valueLabel('kind', 'gear', 'item')).toBe('Ausrüstung');
  });

  it('lässt unbekannte Codes unverändert', () => {
    expect(valueLabel('kind', 'boon')).toBe('boon');
    expect(valueLabel('kind', 'trap', 'hazard')).toBe('trap');
    expect(valueLabel('attitude', 'misstrauisch')).toBe('misstrauisch');
  });

  it('lässt Felder ohne Tabelle unverändert', () => {
    expect(valueLabel('languages', 'Common')).toBe('Common');
  });

  it('vergleicht ohne Groß- und Kleinschreibung', () => {
    expect(valueLabel('rarity', 'Rare')).toBe('selten');
    expect(valueLabel('alignment', 'Lawful Evil')).toBe('rechtschaffen böse');
  });

  it('kennt Codes mit Leerzeichen', () => {
    expect(valueLabel('rarity', 'very rare')).toBe('sehr selten');
  });

  it('zeigt den Originalwert, wenn es keinen Eintrag gibt', () => {
    expect(valueLabel('rarity', 'Varies')).toBe('Varies');
  });

  it('kennt alle neun Gesinnungen und gesinnungslos', () => {
    const codes = ['lawful good', 'neutral good', 'chaotic good', 'lawful neutral', 'neutral',
      'chaotic neutral', 'lawful evil', 'neutral evil', 'chaotic evil', 'unaligned'];

    expect(codes.map(code => valueLabel('alignment', code))).toEqual([
      'rechtschaffen gut', 'neutral gut', 'chaotisch gut', 'rechtschaffen neutral', 'neutral',
      'chaotisch neutral', 'rechtschaffen böse', 'neutral böse', 'chaotisch böse', 'gesinnungslos']);
  });
});
