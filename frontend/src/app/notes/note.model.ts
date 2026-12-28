import { Issue } from "../issues/issue.model";

export interface NoteSummary {
  path: string;
  title: string;
  category: string | null;
  tags: string[];
}

export interface NoteRef {
  path: string;
  title: string;
}

export interface LinkView {
  target: string;
  displayText: string | null;
  targetPath: string | null;
  field: string | null;
}

export interface NoteDetail {
  path: string;
  title: string;
  category: string | null;
  frontmatter: Record<string, unknown>;
  tags: string[];
  html: string;
  links: LinkView[];
  backlinks: NoteRef[];
  embeds: string[];
  toc: TocEntry[];
  issues: Issue[];
}

export interface SearchHit {
  path: string;
  title: string;
  category: string | null;
  snippet: string;
}

export interface TocEntry {
  level: number;
  text: string;
  id: string;
}
