import { UrlMatchResult, UrlSegment } from '@angular/router';

export function notePathMatcher(segments: UrlSegment[]): UrlMatchResult | null {
  if (segments.length < 2 || segments[0].path !== 'notes') {
    return null;
  }
  const path = segments.slice(1).map(segment => segment.path).join('/');
  // Die URL kommt ohne .md (siehe noteUrl), die API braucht den Dateipfad mit .md.
  // Alte Lesezeichen mit .md funktionieren weiter.
  const filePath = path.endsWith('.md') ? path : `${path}.md`;
  return { consumed: segments, posParams: { path: new UrlSegment(filePath, {}) } };
}

/**
 * Adresse einer Notiz in der Anwendung, ohne .md am Ende.
 * Mit Dateiendung hält der Webserver die Adresse für eine Datei und liefert beim
 * Neuladen oder in einem neuen Tab nicht die Anwendung aus.
 */
export function noteUrl(path: string): string {
  return '/notes/' + path.replace(/\.md$/, '');
}
