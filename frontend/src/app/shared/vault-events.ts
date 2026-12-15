import { DestroyRef, inject, Injectable } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RxStomp, RxStompState } from '@stomp/rx-stomp';
import { map, share } from 'rxjs';
import { StompConnection } from './stomp-connections';

export interface VaultChange {
  upserted: string[];
  removed: string[];
  full: boolean;
}

@Injectable({ providedIn: 'root' })
export class VaultEvents {
  private connection = inject(StompConnection);

  readonly changes$ = this.connection.watch('/topic/vault').pipe(
    map(message => JSON.parse(message.body) as VaultChange),
    share(),
  );

  readonly connected = this.connection.connected;
}
