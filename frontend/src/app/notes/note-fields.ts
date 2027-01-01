import { fieldLabel } from "./field-labels";
import { LinkView, NoteDetail } from "./note.model";
import { STAT_KEYS } from "./stat-block/stat-block";
import { valueLabel } from "./value-labels";

const HIDDEN_KEYS = new Set([
  'category', 'aliases', 'tags',
  'statblock', 'name', 'cssclasses', 'obsidianUIMode', 'NoteIcon', 'image', 'token',
]);

/**
 * Leere Werte und verschachtelte Werte wie Bildkarten, Stufen oder Aktionen eines Monsters
 * stehen nicht in der Infobox, sie bekommen später eigene Darstellungen.
 */
function isShown(value: unknown): boolean {
  if (value == null || value === '') {
    return false;
  }
  if (Array.isArray(value)) {
    return value.length > 0 && value.every(v => v == null || typeof v !== 'object');
  }
  return typeof value !== 'object';
}

interface FieldPart {
  text: string;
  path?: string;
}

const WIKILINK = /\[\[([^\]|#]+)(?:#[^\]|]*)?(?:\|([^\]]+))?]]/g;
const SINGLE_WIKILINK = /^\[\[([^\]|#]+)(?:#[^\]|]*)?(?:\|([^\]]+))?]]$/;

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/;
const ISO_DATE_TIME = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/;


function formatDate(text: string): string | null {
  if (ISO_DATE.test(text)) {
    return new Date(`${text}T00:00:00`)
      .toLocaleDateString('de-DE', { day: 'numeric', month: 'long', year: 'numeric' });
  }
  if (ISO_DATE_TIME.test(text)) {
    return new Date(text)
      .toLocaleString('de-DE', { day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' });
  }
  return null;
}

function toParts(value: unknown, links: LinkView[], field: string, category: string | null): FieldPart[] {
  if (Array.isArray(value)) {
    return value.flatMap(element => toParts(element, links, field, category));
  }
  const text = String(value).trim();
  const date = formatDate(text);
  if (date) {
    return [{ text: date }];
  }
  const match = SINGLE_WIKILINK.exec(text);
  if (!match) {
    const plain = text.replace(WIKILINK, (_, target, alias) => alias ?? target);
    // Nur reine Codes übersetzen, Text mit eingebetteten Links bleibt wie er ist
    return [{ text: plain === text ? valueLabel(field, text, category) : plain }];
  }
  const [, target, alias] = match;
  const link = links.find(l => l.target === target.trim());
  return [{ text: alias ?? target, path: link?.targetPath ?? undefined }];
}



export function infoFields(note: NoteDetail) {
  return Object.entries(note.frontmatter)
    .filter(([key, value]) => !HIDDEN_KEYS.has(key) && !STAT_KEYS.has(key) && isShown(value))
    .map(([key, value]) => ({
      key,
      label: fieldLabel(key),
      parts: toParts(value, note.links.filter(l => l.field === key), key, note.category),
    }));
}
