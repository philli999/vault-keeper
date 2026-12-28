import { HttpClient } from '@angular/common/http';
import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatToolbarModule } from '@angular/material/toolbar'
import { MatSidenavModule } from '@angular/material/sidenav'
import { MatTooltipModule } from '@angular/material/tooltip'
import { MatBadgeModule } from '@angular/material/badge'
import { RouterOutlet, RouterLink, Router } from '@angular/router';
import { map, catchError, of } from 'rxjs';
import { AppInfo } from '../../info/app-info';
import { CATEGORY_GROUPS } from '../../notes/categories';
import { SearchField } from '../../search/search-field/search-field';
import { VaultEvents } from '../../shared/vault-events';
import { BreakpointObserver, Breakpoints } from '@angular/cdk/layout';
import { Auth } from '../../shared/auth';
import { IssueStore } from '../../issues/issue-store';

@Component({
  imports: [RouterOutlet, RouterLink, MatBadgeModule, MatToolbarModule, MatSidenavModule,
    MatListModule, MatIconModule, MatButtonModule, MatTooltipModule, SearchField],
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


  protected categoryGroups = CATEGORY_GROUPS;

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

  async logout() {
    await this.auth.logout();
    await this.router.navigateByUrl('/login');
  }
}
