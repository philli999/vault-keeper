import { Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { noteUrl } from '../../notes/note-path-matcher';
import { cellText } from '../area-values';
import { Column, LinkValue } from '../area.model';

@Component({
  imports: [RouterLink, MatIconModule],
  selector: 'app-area-cell',
  styleUrl: './area-cell.scss',
  templateUrl: './area-cell.html',
})
export class AreaCell {
  value = input<unknown>();
  column = input.required<Column>();
  category = input.required<string>();

  protected noteUrl = noteUrl;
  protected text = computed(() => cellText(this.value(), this.column(), this.category()));
  protected links = computed(() => {
    const v = this.value();
    return (Array.isArray(v) ? v : v ? [v] : []) as LinkValue[];
  });
}
