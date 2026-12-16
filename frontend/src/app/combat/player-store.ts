import { HttpClient } from "@angular/common/http";
import { Injectable, inject, signal } from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { map } from "rxjs";
import { StompConnection } from "../shared/stomp-connections";
import { newer } from "./combat-store";
import { PlayerView } from "./combat.model";

@Injectable()
export class PlayerStore {
  private connection = inject(StompConnection);
  readonly view = signal<PlayerView | undefined>(undefined);

  constructor() {
    this.connection.watch('/topic/combat/players').pipe(
      map(m => JSON.parse(m.body) as PlayerView),
      takeUntilDestroyed(),
    ).subscribe(v => this.view.update(current => newer(current, v)));

    inject(HttpClient).get<PlayerView>('/api/combat/players')
      .subscribe(v => this.view.update(current => newer(current, v)));
  }
}
