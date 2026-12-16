import { Component, inject } from "@angular/core";
import { MatChipsModule } from "@angular/material/chips";
import { MatIconModule } from "@angular/material/icon";
import { StompConnection } from "../../shared/stomp-connections";
import { HP_STATUS_LABELS } from "../combat.model";
import { PlayerStore } from "../player-store";

@Component({
  selector: 'app-play-page',
  imports: [MatIconModule, MatChipsModule],
  providers: [PlayerStore],
  templateUrl: './play-page.html',
  styleUrl: './play-page.scss',
})
export class PlayPage {
  protected view = inject(PlayerStore).view;
  protected connected = inject(StompConnection).connected;
  protected labels = HP_STATUS_LABELS;
}
