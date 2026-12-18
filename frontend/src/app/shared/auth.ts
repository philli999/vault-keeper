import { HttpClient, HttpParams } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { CanMatchFn, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Csrf } from './csrf';
import { StompConnection } from './stomp-connections';

export interface Me {
  name: string | null;
  dm: boolean;
}

@Injectable({ providedIn: 'root' })
export class Auth {
  private http = inject(HttpClient);
  private csrf = inject(Csrf);
  private stomp = inject(StompConnection);

  readonly me = signal<Me | null>(null);
  readonly isDm = computed(() => this.me()?.dm === true);

  async init(): Promise<void> {
    await this.csrf.refresh();
    await this.loadMe();
  }

  async login(username: string, password: string): Promise<void> {
    const body = new HttpParams().set('username', username).set('password', password);
    await firstValueFrom(this.http.post('/api/login', body));
    await this.afterChange();
  }

  async logout(): Promise<void> {
    await firstValueFrom(this.http.post('/api/logout', null));
    await this.afterChange();
  }

  private async afterChange(): Promise<void> {
    await this.csrf.refresh();   // Spring tauscht das Token bei Login und Logout aus
    await this.loadMe();
    await this.stomp.reconnect();
  }

  private async loadMe(): Promise<void> {
    this.me.set(await firstValueFrom(this.http.get<Me>('/api/me')));
  }

  clear(): void {
    this.me.set(null);
  }
}

export const dmGuard: CanMatchFn = () =>
  inject(Auth).isDm() || inject(Router).createUrlTree(['/login']);
