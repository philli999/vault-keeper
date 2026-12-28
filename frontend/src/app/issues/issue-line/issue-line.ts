import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { Issue } from '../issue.model';
import { noteUrl } from '../../notes/note-path-matcher';

@Component({
  imports: [RouterLink, MatIconModule],
  selector: 'app-issue-line',
  styleUrl: './issue-line.scss',
  templateUrl: './issue-line.html',
  host: { '[class]': 'severityClass()' },
})
export class IssueLine {
  issue = input.required<Issue>();
  showTitle = input(true);

  protected noteUrl = noteUrl;
  protected severityClass = computed(() => this.issue().severity.toLowerCase());
  protected icon = computed(() => (this.issue().severity === 'ERROR' ? 'error' : 'warning'));
}
