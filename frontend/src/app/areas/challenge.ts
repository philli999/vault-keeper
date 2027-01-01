/**
 * Herausforderungsgrad als Zahl, damit er richtig sortiert und sich als Bereich filtern lässt:
 * "1/8" → 0,125, "1/2" → 0,5, "2" → 2. YAML liefert "1/4" als Text, "0.25" oder 3 als Zahl.
 * Leeres und Unbekanntes ergibt NaN.
 */
export function challengeValue(cr: unknown): number {
  if (typeof cr === 'number') return cr;
  const text = String(cr ?? '').trim();
  const fraction = /^(\d+)\s*\/\s*(\d+)$/.exec(text);
  if (fraction) return Number(fraction[1]) / Number(fraction[2]);
  return text === '' ? NaN : Number(text);
}

/** Vergleich für die Sortierung, Unbekanntes am Ende. */
export function compareChallenge(a: unknown, b: unknown): number {
  const va = challengeValue(a);
  const vb = challengeValue(b);
  if (Number.isNaN(va) || Number.isNaN(vb)) return Number(Number.isNaN(va)) - Number(Number.isNaN(vb));
  return va - vb;
}
