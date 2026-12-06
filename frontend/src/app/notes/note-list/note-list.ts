import { Component, inject, input } from '@angular/core';
import { NoteApi } from '../note-api';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatListModule } from '@angular/material/list';
import { RouterLink } from '@angular/router';
import { MatChipsModule } from '@angular/material/chips';
import { CATEGORIES, categoryLabel } from '../categories';

@Component({
  imports: [MatListModule, MatProgressBarModule, RouterLink, MatChipsModule],
  selector: 'app-note-list',
  styleUrl: './note-list.scss',
  templateUrl: './note-list.html',
})
export class NoteList {
  private api = inject(NoteApi);

  protected categories = CATEGORIES;
  protected categoryLabel = categoryLabel;


  category = input<string>();
  tag = input<string>();

  notes = this.api.list(this.category, this.tag);
}
