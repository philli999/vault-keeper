import { cellText, compareCells, matchesFilter, rawValues } from './area-values';
import { Column } from './area.model';

const col = (field: string, type: Column['type']): Column => ({ field, label: field, type, filterable: true });

describe('rawValues', () => {
  it('liefert leere Werte als leere Liste', () => {
    expect(rawValues(undefined)).toEqual([]);
    expect(rawValues(null)).toEqual([]);
    expect(rawValues('')).toEqual([]);
  });

  it('faltet Listen und Links auf', () => {
    expect(rawValues(['forest', 'urban'])).toEqual(['forest', 'urban']);
    expect(rawValues({ text: 'Dornbach', path: 'Orte/Dornbach.md' })).toEqual(['Dornbach']);
    expect(rawValues([{ text: 'A', path: null }, { text: 'B', path: 'b.md' }])).toEqual(['A', 'B']);
  });

  it('macht Zahlen und Wahrheitswerte zu Text', () => {
    expect(rawValues(3)).toEqual(['3']);
    expect(rawValues(0)).toEqual(['0']);
    expect(rawValues(true)).toEqual(['true']);
  });
});

describe('cellText', () => {
  it('übersetzt Codes je nach Kategorie', () => {
    expect(cellText('hostile', col('attitude', 'CODE'), 'npc')).toBe('feindselig');
    expect(cellText('active', col('status', 'CODE'), 'campaign')).toBe('läuft');
  });

  it('übersetzt jedes Element einer Liste', () => {
    expect(cellText(['female', 'male'], col('gender', 'LIST'), 'npc')).toBe('weiblich, männlich');
  });

  it('lässt Text und unbekannte Codes stehen', () => {
    expect(cellText('Hauptfrau der Stadtwache', col('role', 'TEXT'), 'npc')).toBe('Hauptfrau der Stadtwache');
    expect(cellText('misstrauisch', col('attitude', 'CODE'), 'npc')).toBe('misstrauisch');
  });

  it('zeigt bei Wahrheitswerten nur ja', () => {
    expect(cellText(true, col('ritual', 'BOOLEAN'), 'spell')).toBe('ja');
    expect(cellText(false, col('ritual', 'BOOLEAN'), 'spell')).toBe('');
  });

  it('zeigt bei Links den Text', () => {
    expect(cellText({ text: 'Dornbach', path: 'x.md' }, col('location', 'LINK'), 'npc')).toBe('Dornbach');
  });
});

describe('matchesFilter', () => {
  it('vergleicht Codes ohne Groß- und Kleinschreibung', () => {
    expect(matchesFilter('Hostile', col('attitude', 'CODE'), 'hostile')).toBe(true);
    expect(matchesFilter('friendly', col('attitude', 'CODE'), 'hostile')).toBe(false);
  });

  it('findet einen Wert in einer Liste', () => {
    expect(matchesFilter(['sorcerer', 'wizard'], col('classes', 'LIST'), 'wizard')).toBe(true);
    expect(matchesFilter(['cleric'], col('classes', 'LIST'), 'wizard')).toBe(false);
  });

  it('prüft Wahrheitswerte gegen true und false aus der Adresse', () => {
    const ritual = col('ritual', 'BOOLEAN');
    expect(matchesFilter(true, ritual, 'true')).toBe(true);
    expect(matchesFilter(false, ritual, 'false')).toBe(true);
    expect(matchesFilter(undefined, ritual, 'false')).toBe(true);
    expect(matchesFilter(undefined, ritual, 'true')).toBe(false);
  });

  it('vergleicht Grad 0 als Text', () => {
    expect(matchesFilter(0, col('level', 'NUMBER'), '0')).toBe(true);
    expect(matchesFilter(3, col('level', 'NUMBER'), '0')).toBe(false);
  });

  it('passt nicht auf eine leere Zelle', () => {
    expect(matchesFilter(undefined, col('attitude', 'CODE'), 'hostile')).toBe(false);
  });
});

describe('compareCells', () => {
  it('sortiert Zahlen als Zahlen', () => {
    const level = col('level', 'NUMBER');
    expect(compareCells(2, 10, level, 'spell')).toBeLessThan(0);
    expect(compareCells(10, 2, level, 'spell')).toBeGreaterThan(0);
  });

  it('sortiert Text deutsch, nach dem angezeigten Wert', () => {
    const attitude = col('attitude', 'CODE');
    // feindselig < freundlich < neutral, obwohl hostile > friendly
    expect(compareCells('hostile', 'friendly', attitude, 'npc')).toBeLessThan(0);
    expect(compareCells('Ärger', 'Zorn', col('role', 'TEXT'), 'npc')).toBeLessThan(0);
  });

  it('stellt leere Zellen ans Ende', () => {
    const role = col('role', 'TEXT');
    expect(compareCells(undefined, 'Wache', role, 'npc')).toBeGreaterThan(0);
    expect(compareCells('Wache', undefined, role, 'npc')).toBeLessThan(0);
    expect(compareCells(undefined, undefined, role, 'npc')).toBe(0);
  });
});

describe('Herausforderungsgrad und Zaubergrad', () => {
  it('sortiert den Herausforderungsgrad nach seinem Wert', () => {
    const cr = col('cr', 'CHALLENGE');
    expect(compareCells('1/2', '1/4', cr, 'monster')).toBeGreaterThan(0);
    expect(compareCells('2', '10', cr, 'monster')).toBeLessThan(0);
    expect(compareCells(undefined, '1/8', cr, 'monster')).toBeGreaterThan(0);
  });

  it('zeigt Grad 0 bei Zaubern als Zaubertrick und andere Grade als Zahl', () => {
    const level = col('level', 'NUMBER');
    expect(cellText(0, level, 'spell')).toBe('Zaubertrick');
    expect(cellText(3, level, 'spell')).toBe('3');
  });

  it('lässt Zahlen anderer Kategorien unverändert', () => {
    expect(cellText(0, col('level', 'NUMBER'), 'pc')).toBe('0');
    expect(cellText(12, col('cost', 'NUMBER'), 'item')).toBe('12');
  });
});

