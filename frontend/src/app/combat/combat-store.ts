import { HttpClient } from "@angular/common/http";
import { Injectable, inject, signal } from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { map } from "rxjs";
import { StompConnection } from "../shared/stomp-connections";
import { Combat, CombatCommand } from "./combat.model";

export function newer<T extends { version: number }>(current: T | undefined, next: T): T {
    return !current || next.version > current.version ? next : current;
}

@Injectable()
export class CombatStore {
    private connection = inject(StompConnection);
    readonly combat = signal<Combat | undefined>(undefined);
    readonly errors$ = this.connection.watch('/user/queue/errors').pipe(map(m => m.body));

    constructor() {
        this.connection.watch('/topic/combat').pipe(
            map(m => JSON.parse(m.body) as Combat),
            takeUntilDestroyed(),
        ).subscribe(c => this.combat.update(current => newer(current, c)));

        inject(HttpClient).get<Combat>('/api/combat')
            .subscribe(c => this.combat.update(current => newer(current, c)));
    }

    send(command: CombatCommand) {
        this.connection.publish('/app/combat', command);
    }

    undo() { this.connection.publish('/app/combat/undo', {}); }
}
