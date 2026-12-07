import { Component, inject } from '@angular/core';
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

  search = new FormControl('', { nonNullable: true });

constructor() {
  this.search.valueChanges.pipe(
    debounceTime(300),
    map(q => q.trim()),
    distinctUntilChanged(),
    filter(q => q.length >= 2),
    takeUntilDestroyed(),
  ).subscribe(q => this.router.navigate(['/search'], { queryParams: { q } }));
}
}
