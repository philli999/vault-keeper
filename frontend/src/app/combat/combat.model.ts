export type CombatCommand =
    | { type: 'start' }
    | { type: 'nextTurn' }
    | {
        type: 'add'; name: string; side: Side; initiative: number; initiativeBonus: number;
        maxHp: number; ac: number | null; hidden: boolean; notePath: string | null
    }
    | { type: 'damage'; id: string; amount: number }
    | { type: 'heal'; id: string; amount: number }
    | { type: 'remove'; id: string }
    | { type: 'addCondition'; id: string; name: string; rounds: number | null; }
    | { type: 'removeCondition'; id: string; name: string }
    | { type: 'setHidden'; id: string; hidden: boolean }
    | { type: 'end' }
    ;

export type Side = 'PARTY' | 'ENEMY' | 'NEUTRAL';

export const SIDES: { value: Side; label: string }[] = [
    { value: 'PARTY', label: 'Gruppe' },
    { value: 'ENEMY', label: 'Gegner' },
    { value: 'NEUTRAL', label: 'Neutral' },
];

export type HpStatus = 'UNVERLETZT' | 'ANGESCHLAGEN' | 'SCHWER_VERLETZT' | 'KAMPFUNFAEHIG';

export interface Condition {
  name: string;
  remainingRounds: number | null;
}

export interface Combatant {
  id: string;
  name: string;
  side: Side;
  initiative: number;
  initiativeBonus: number;
  hp: number;
  maxHp: number;
  ac: number | null;
  conditions: Condition[];
  hidden: boolean;
  notePath: string | null;
  defeated: boolean;
}

export interface Combat {
  combatants: Combatant[];
  round: number;
  active: string | null;
  version: number;
}

export interface PlayerEntry {
  id: string;
  name: string;
  side: Side;
  active: boolean;
  hp?: number;
  maxHp?: number;
  status?: HpStatus;
  conditions: Condition[];
}

export interface PlayerView {
  round: number;
  combatants: PlayerEntry[];
  version: number;
}

export const HP_STATUS_LABELS: Record<HpStatus, string> = {
  UNVERLETZT: 'Unverletzt',
  ANGESCHLAGEN: 'Angeschlagen',
  SCHWER_VERLETZT: 'Schwer verletzt',
  KAMPFUNFAEHIG: 'Kampfunfähig',
};
