import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterOutlet } from '@angular/router';
import { map, catchError, of } from 'rxjs';
import { AppInfo } from './info/app-info';

@Component({
  imports: [RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private http = inject(HttpClient);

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
