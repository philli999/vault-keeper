export type AreaGroup = 'CAMPAIGNS' | 'COMPENDIUM' | 'WORLD' | 'LIBRARY';
export type ColumnType = 'TEXT' | 'LINK' | 'NUMBER' | 'CHALLENGE' | 'BOOLEAN' | 'CODE' | 'LIST';

export interface Column { field: string; label: string; type: ColumnType; filterable: boolean; }

export interface Area {
  key: string; group: AreaGroup; label: string; icon: string;
  category: string; columns: Column[]; count: number;
}

export interface LinkValue { text: string; path: string | null; }

export interface AreaRow { path: string; title: string; values: Record<string, unknown>; }

export const GROUP_LABELS: Record<AreaGroup, string> = {
  CAMPAIGNS: 'Kampagnen', COMPENDIUM: 'Kompendium', WORLD: 'Welt', LIBRARY: 'Bibliothek',
};
