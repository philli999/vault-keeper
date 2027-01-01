import { Component, input, booleanAttribute, output, inject, computed } from "@angular/core";
import { MatCardModule } from "@angular/material/card";
import { MatListModule } from "@angular/material/list";
import { DomSanitizer } from "@angular/platform-browser";
import { RouterLink, Router } from "@angular/router";
import { IssueLine } from "../../issues/issue-line/issue-line";
import { categoryLabel } from "../categories";
import { noteUrl } from "../note-path-matcher";
import { NoteDetail } from "../note.model";
import { StatBlock } from "../stat-block/stat-block";
import { infoFields } from "../note-fields";

@Component({
  selector: 'app-note-view',
  imports: [MatListModule, MatCardModule, RouterLink, StatBlock, IssueLine],
  templateUrl: './note-view.html',
  styleUrl: './note-view.scss',
  host: { '[class.compact]': 'compact()' },
})
export class NoteView {
  note = input.required<NoteDetail>();
  compact = input(false, { transform: booleanAttribute });

  /** Ein Klick auf einen Wikilink im Text. Wer die Notiz zeigt, entscheidet, was passiert. */
  linkClick = output<string>();

  private router = inject(Router);
  private sanitizer = inject(DomSanitizer);
  protected categoryLabel = categoryLabel;
  protected noteUrl = noteUrl;

  /** Das Backend escaped HTML und prüft URLs selbst; Angulars Sanitizer würde sonst die IDs der Überschriften entfernen. */
  protected html = computed(() => this.sanitizer.bypassSecurityTrustHtml(this.note().html));
  protected fields = computed(() => infoFields(this.note()));
  protected hasErrors = computed(() => (this.note().issues ?? []).some(i => i.severity === 'ERROR'));

  onBodyClick(event: MouseEvent) {
    const href = (event.target as HTMLElement).closest('a')?.getAttribute('href');
    if (href?.startsWith('/notes/') && event.button === 0 && !event.ctrlKey && !event.metaKey) {
      event.preventDefault();
      this.linkClick.emit(href);
    }
  }

  protected goTo(id: string) {
    this.router.navigate([], { fragment: id, replaceUrl: true });
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
}
