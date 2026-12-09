import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterOutlet, RouterLink } from '@angular/router';
import { map, catchError, of } from 'rxjs';
import { AppInfo } from './info/app-info';
import { MatToolbarModule } from '@angular/material/toolbar';
import { SearchField } from './search/search-field/search-field';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatButtonModule } from '@angular/material/button';
import { CATEGORIES } from './notes/categories';
import { BreakpointObserver, Breakpoints } from '@angular/cdk/layout';
import { VaultEvents } from './shared/vault-events';

@Component({
  imports: [RouterOutlet, RouterLink, MatToolbarModule, MatSidenavModule,
    MatListModule, MatIconModule, MatButtonModule, MatTooltipModule, SearchField],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private http = inject(HttpClient);
  protected connected = inject(VaultEvents).connected;

  protected categories = CATEGORIES;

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

  backendInfo = toSignal(
    this.http.get<AppInfo>('/api/info').pipe(
      catchError(() => of(null)),
    )
  );
}
