import { Routes } from '@angular/router';
import { notePathMatcher } from './notes/note-path-matcher';

export const routes: Routes = [
  { path: '', title: 'Notizen',
    loadComponent: () => import('./notes/note-list/note-list').then(m => m.NoteList) },
  { matcher: notePathMatcher,
    loadComponent: () => import('./notes/note-detail/note-detail').then(m => m.NoteDetail) },
  { path: 'search', title: 'Suche',
    loadComponent: () => import('./search/search-page/search-page').then(m => m.SearchPage) },
  { path: '**', title: 'Nicht gefunden',
    loadComponent: () => import('./shared/not-found/not-found').then(m => m.NotFound) },
];
