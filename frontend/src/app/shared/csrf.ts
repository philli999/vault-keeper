import { HttpClient, HttpInterceptorFn } from "@angular/common/http";
import { Injectable, inject, signal } from "@angular/core";
import { firstValueFrom } from "rxjs";

export interface CsrfToken { headerName: string; token: string; }

@Injectable({ providedIn: 'root' })
export class Csrf {
  private http = inject(HttpClient);
  readonly token = signal<CsrfToken | null>(null);

  async refresh(): Promise<CsrfToken> {
    const token = await firstValueFrom(this.http.get<CsrfToken>('/api/csrf'));
    this.token.set(token);
    return token;
  }
}

export const csrfInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(Csrf).token();
  if (!token || req.method === 'GET' || req.method === 'HEAD') {
    return next(req);
  }
  return next(req.clone({ setHeaders: { [token.headerName]: token.token } }));
};
