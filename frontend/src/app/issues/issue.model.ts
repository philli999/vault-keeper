export interface Issue {
  path: string | null;
  title: string | null;
  severity: 'WARNING' | 'ERROR';
  message: string;
}
