import { afterNextRender, booleanAttribute, Component, ElementRef, inject, input, output, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ReactiveFormsModule, FormControl } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Router } from '@angular/router';
import { debounceTime, map, distinctUntilChanged, filter } from 'rxjs';

@Component({
  selector: 'app-search-field',
  imports: [ReactiveFormsModule, MatFormFieldModule, MatInputModule],
  templateUrl: './search-field.html',
  styleUrl: './search-field.scss',
})
export class SearchField {
  private router = inject(Router);

  /** Setzt den Cursor ins Feld, sobald es erscheint, etwa nach einem Tipp auf die Lupe auf dem Handy. */
  autofocus = input(false, { transform: booleanAttribute });
  /** Escape im Feld: wer das Feld aufgeklappt hat, klappt es wieder zu. */
  dismiss = output<void>();

  private input = viewChild.required<ElementRef<HTMLInputElement>>('input');

  /** Beginnt mit dem Suchtext aus der Adresse, damit er beim Auf- und Zuklappen nicht verloren geht. */
  search = new FormControl(this.router.parseUrl(this.router.url).queryParams['q'] ?? '', { nonNullable: true });

  constructor() {
    this.search.valueChanges.pipe(
      debounceTime(300),
      map(q => q.trim()),
      distinctUntilChanged(),
      filter(q => q.length >= 2),
      takeUntilDestroyed(),
    ).subscribe(q => this.router.navigate(['/search'], { queryParams: { q } }));

    afterNextRender(() => {
      if (this.autofocus()) this.input().nativeElement.focus();
    });
  }
}
