export interface SnippetPart {
  text: string;
  hit: boolean;
}

export function splitSnippet(snippet: string): SnippetPart[] {
      return snippet
    .split(/«(.*?)»/)
    .map((text, i) => ({ text, hit: i % 2 === 1 }))
    .filter(part => part.text.length > 0);
}
