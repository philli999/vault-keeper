import { Routes } from '@angular/router';
import { notePathMatcher } from './notes/note-path-matcher';
import { dmGuard } from './shared/auth';

export const routes: Routes = [
  {
    path: 'login', title: 'Anmelden',
    loadComponent: () => import('./auth/login-page/login-page').then(m => m.LoginPage)
  },
  {
    path: 'play', title: 'Kampf',
    loadComponent: () => import('./combat/play-page/play-page').then(m => m.PlayPage)
  },
  {
    path: '',
    canMatch: [dmGuard],
    loadComponent: () => import('./layout/shell/shell').then(m => m.Shell),
    children: [
      {
        path: '', pathMatch: 'full', title: 'Vault Keeper',
        loadComponent: () => import('./home/home-page/home-page').then(m => m.HomePage)
      },
      {
        path: 'notizen', title: 'Notizen',
        loadComponent: () => import('./notes/note-list/note-list').then(m => m.NoteList)
      },
      {
        matcher: notePathMatcher,
        loadComponent: () => import('./notes/note-detail/note-detail').then(m => m.NoteDetail)
      },
      {
        path: 'search', title: 'Suche',
        loadComponent: () => import('./search/search-page/search-page').then(m => m.SearchPage)
      },
      {
        path: 'combat', title: 'Kampf',
        loadComponent: () => import('./combat/combat-page/combat-page').then(m => m.CombatPage)
      },
      {
        path: 'graph', title: 'Graph',
        loadComponent: () => import('./graph/graph-page/graph-page').then(m => m.GraphPage)
      },
      {
        path: 'issues', title: 'Warnungen',
        loadComponent: () => import('./issues/issue-page/issue-page').then(m => m.IssuePage)
      },
      {
        path: 'bereich/:key', title: 'Bereich',
        loadComponent: () => import('./areas/area-page/area-page').then(m => m.AreaPage)
      },
      {
        path: '**', title: 'Nicht gefunden',
        loadComponent: () => import('./shared/not-found/not-found').then(m => m.NotFound)
      },
      { path: '**', redirectTo: 'login' },
    ],
  },
];
