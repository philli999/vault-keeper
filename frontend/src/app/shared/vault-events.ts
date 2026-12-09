import { DestroyRef, inject, Injectable } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RxStomp, RxStompState } from '@stomp/rx-stomp';
import { map, share } from 'rxjs';

export interface VaultChange {
  upserted: string[];
  removed: string[];
  full: boolean;
}

@Injectable({ providedIn: 'root' })
export class VaultEvents {
  private stomp = new RxStomp();

  readonly changes$ = this.stomp.watch('/topic/vault').pipe(
    map(message => JSON.parse(message.body) as VaultChange),
    share(),
  );

  readonly connected = toSignal(
    this.stomp.connectionState$.pipe(map(state => state === RxStompState.OPEN)),
    { initialValue: false },
  );

  constructor() {
    const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
    this.stomp.configure({ brokerURL: `${protocol}://${location.host}/ws`, reconnectDelay: 2000 });
    this.stomp.activate();
    inject(DestroyRef).onDestroy(() => this.stomp.deactivate());
  }
}
