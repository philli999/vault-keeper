import { Column, LinkValue } from './area.model';
import { valueLabel } from '../notes/value-labels';
import { compareChallenge } from './challenge';

function isLink(v: unknown): v is LinkValue {
    return typeof v === 'object' && v !== null && 'text' in v;
}

/** Die Rohwerte einer Zelle als Text, Listen aufgefaltet: Grundlage für Filter und Menüs. */
export function rawValues(value: unknown): string[] {
    if (value === undefined || value === null || value === '') return [];
    if (Array.isArray(value)) return value.flatMap(rawValues);
    if (isLink(value)) return [value.text];
    return [String(value)];
}

/** Der angezeigte Text einer Zelle, Codes übersetzt. */
export function cellText(value: unknown, column: Column, category: string): string {
    const values = rawValues(value);
    // Auch Zahlen: bei Zaubern wird Grad 0 zu "Zaubertrick", andere Zahlen bleiben, wie sie sind
    if (column.type === 'CODE' || column.type === 'LIST' || column.type === 'NUMBER') {
        return values.map(v => valueLabel(column.field, v, category)).join(', ');
    }
    if (column.type === 'BOOLEAN') return value === true ? 'ja' : '';
    return values.join(', ');
}

/** Passt eine Zelle zum Filterwert aus der Adresse? */
export function matchesFilter(value: unknown, column: Column, filter: string): boolean {
    if (column.type === 'BOOLEAN') return String(value === true) === filter;
    return rawValues(value).some(v => v.toLowerCase() === filter.toLowerCase());
}

/** Vergleich zweier Zellen für die Sortierung. Leere Zellen stehen immer am Ende. */
export function compareCells(a: unknown, b: unknown, column: Column, category: string): number {
    const ea = rawValues(a).length === 0;
    const eb = rawValues(b).length === 0;
    if (ea || eb) return Number(ea) - Number(eb);
    if (column.type === 'NUMBER') return Number(a) - Number(b);
    if (column.type === 'CHALLENGE') return compareChallenge(a, b);
    return cellText(a, column, category).localeCompare(cellText(b, column, category), 'de');
}
