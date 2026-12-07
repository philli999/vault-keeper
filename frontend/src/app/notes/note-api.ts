import { Injectable } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { NoteDetail, NoteSummary, SearchHit } from './note.model';

@Injectable({ providedIn: 'root' })
export class NoteApi {

  list(category: () => string | undefined, tag: () => string | undefined) {
    return httpResource<NoteSummary[]>(() => {
      const params: Record<string, string> = {};
      const c = category();
      const t = tag();
      if (c) params['category'] = c;
      if (t) params['tag'] = t;
      return { url: '/api/notes', params };
    }, { defaultValue: [] });
  }

  detail(path: () => string) {
    return httpResource<NoteDetail>(() => `/api/notes/${encodeNotePath(path())}`);
  }

  search(q: () => string) {
    return httpResource<SearchHit[]>(() => {
      const query = q().trim();
      return query.length >= 2 ? { url: '/api/search', params: { q: query } } : undefined;
    }, { defaultValue: [] });
  }
}

export function encodeNotePath(path: string): string {
  return path.split('/').map(encodeURIComponent).join('/');
}
