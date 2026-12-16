import { Injectable, inject, DestroyRef } from "@angular/core";
import { toSignal } from "@angular/core/rxjs-interop";
import { RxStomp, RxStompState } from "@stomp/rx-stomp";
import { map } from "rxjs";
import { Csrf } from "./csrf";

@Injectable({ providedIn: 'root' })
export class StompConnection {
  private csrf = inject(Csrf);
  private stomp = new RxStomp();

  readonly connected = toSignal(
    this.stomp.connectionState$.pipe(map(s => s === RxStompState.OPEN)),
    { initialValue: false },
  );

  constructor() {
    const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
    this.stomp.configure({
      brokerURL: `${protocol}://${location.host}/ws`,
      reconnectDelay: 2000,
      beforeConnect: async client => {
        const token = await this.csrf.refresh();
        client.configure({ connectHeaders: { [token.headerName]: token.token } });
      },
    });
    this.stomp.activate();
    inject(DestroyRef).onDestroy(() => this.stomp.deactivate());
  }

  watch(destination: string) { return this.stomp.watch(destination); }
  publish(destination: string, body: unknown) { this.stomp.publish({ destination, body: JSON.stringify(body) }); }
  async reconnect() { await this.stomp.deactivate(); this.stomp.activate(); }
}
