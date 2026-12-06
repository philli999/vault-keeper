import { UrlMatchResult, UrlSegment } from '@angular/router';

export function notePathMatcher(segments: UrlSegment[]): UrlMatchResult | null {
  if (segments.length < 2 || segments[0].path !== 'notes') {
    return null;
  }
  const path = segments.slice(1).map(segment => segment.path).join('/');
  return { consumed: segments, posParams: { path: new UrlSegment(path, {}) } };
}
