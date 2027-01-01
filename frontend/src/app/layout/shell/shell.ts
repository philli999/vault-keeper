import { HttpClient } from '@angular/common/http';
import { Component, computed, effect, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatToolbarModule } from '@angular/material/toolbar'
import { MatSidenav, MatSidenavModule } from '@angular/material/sidenav'
import { MatTooltipModule } from '@angular/material/tooltip'
import { MatBadgeModule } from '@angular/material/badge'
import { RouterOutlet, RouterLink, Router, RouterLinkActive, NavigationEnd } from '@angular/router';
import { map, catchError, of, filter, startWith } from 'rxjs';
import { AppInfo } from '../../info/app-info';
import { SearchField } from '../../search/search-field/search-field';
import { VaultEvents } from '../../shared/vault-events';
import { BreakpointObserver, Breakpoints } from '@angular/cdk/layout';
import { Auth } from '../../shared/auth';
import { IssueStore } from '../../issues/issue-store';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatMenuModule } from '@angular/material/menu';
import { AreaStore } from '../../areas/area-store';
import { AreaGroup } from '../../areas/area.model';


export const TOOLS = [
  { path: '/combat', label: 'Kampf', icon: 'swords' },
  { path: '/graph', label: 'Graph', icon: 'hub' },
  { path: '/issues', label: 'Warnungen', icon: 'report' },
  { path: '/notizen', label: 'Alle Notizen', icon: 'apps' },
];

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatBadgeModule, MatToolbarModule,
    MatSidenavModule, MatListModule, MatIconModule, MatButtonModule, MatTooltipModule,
    MatMenuModule, MatProgressBarModule, SearchField],
  selector: 'app-shell',
  styleUrl: './shell.scss',
  templateUrl: './shell.html',
})
export class Shell {
  private http = inject(HttpClient);
  protected connected = inject(VaultEvents).connected;
  private auth = inject(Auth);
  private router = inject(Router);
  protected store = inject(IssueStore);
  protected areas = inject(AreaStore);
  protected tools = TOOLS;


  private url = toSignal(
    this.router.events.pipe(
      filter(e => e instanceof NavigationEnd),
      map(() => this.router.url),
      startWith(this.router.url)),
    { initialValue: this.router.url });


  protected activeGroup = computed<AreaGroup | 'TOOLS' | null>(() => {
    const url = this.url();
    const key = /^\/bereich\/([^/?#]+)/.exec(url)?.[1];
    if (key) {
      return this.areas.list().find(a => a.key === key)?.group ?? null;
    }
    return this.tools.some(t => url.startsWith(t.path)) ? 'TOOLS' : null;
  });

  isHandset = toSignal(
    inject(BreakpointObserver).observe(Breakpoints.Handset).pipe(map(r => r.matches)),
    { initialValue: false },
  );
  backendStatus = toSignal(
    this.http.get<{ status: string }>('/actuator/health').pipe(
      map(r => r.status),
      catchError(() => of('nicht erreichbar')),
    ),
    { initialValue: 'lädt …' },
  );

  protected backendDown = computed(() => {
    const status = this.backendStatus();
    return status !== 'UP' && status !== 'lädt …';
  });

  backendInfo = toSignal(
    this.http.get<AppInfo>('/api/info').pipe(
      catchError(() => of(null)),
    )
  );


  /** Auf dem Handy ist die Suche eine Lupe, die das Feld über die ganze Leiste aufklappt. */
  protected searchOpen = signal(false);

  private sidenav = viewChild.required<MatSidenav>('sidenav');

  constructor() {
    // Wird das Fenster breit, übernimmt die Leiste oben: offene Seitenleiste schließen
    effect(() => {
      if (!this.isHandset()) {
        this.sidenav().close();
        this.searchOpen.set(false);
      }
    });
  }

  async logout() {
    await this.auth.logout();
    await this.router.navigateByUrl('/login');
  }
}
