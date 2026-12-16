import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete'
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { CombatStore } from '../combat-store';
import { Combatant, SIDES, Side } from '../combat.model';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { NoteApi, encodeNotePath } from '../../notes/note-api';
import { NoteDetail } from '../../notes/note.model';
import { noteUrl } from '../../notes/note-path-matcher';

@Component({
  selector: 'app-combat-page',
  imports: [ReactiveFormsModule, RouterLink, MatAutocompleteModule, MatButtonModule, MatCardModule, MatCheckboxModule,
    MatChipsModule, MatFormFieldModule, MatIconModule, MatInputModule, MatProgressBarModule,
    MatSelectModule, MatTooltipModule],
  providers: [CombatStore],
  templateUrl: './combat-page.html',
  styleUrl: './combat-page.scss',
  host: {
  '(document:keydown.control.z)': 'onUndoKey($event)',
},
})
export class CombatPage {
  private store = inject(CombatStore);
  protected combat = this.store.combat;
  protected sides = SIDES;
  protected noteUrl = noteUrl;

  protected form = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: Validators.required }),
    side: new FormControl<Side>('ENEMY', { nonNullable: true }),
    initiative: new FormControl(10, { nonNullable: true }),
    initiativeBonus: new FormControl(0, { nonNullable: true }),
    maxHp: new FormControl(10, { nonNullable: true, validators: [Validators.required, Validators.min(1)] }),
    ac: new FormControl<number | null>(null),
    hidden: new FormControl(false, { nonNullable: true }),
  });

  private http = inject(HttpClient);
  private monsters = inject(NoteApi).list(() => 'monster', () => undefined);
  private typedName = toSignal(this.form.controls.name.valueChanges, { initialValue: '' });
  private notePath = signal<string | null>(null);

  protected suggestions = computed(() => {
    const query = this.typedName().trim().toLowerCase();
    return this.monsters.value().filter(m => m.title.toLowerCase().includes(query));
  });

  async pickMonster(title: string) {
    const note = this.monsters.value().find(m => m.title === title);
    if (!note) return;
    const detail = await firstValueFrom(
      this.http.get<NoteDetail>(`/api/notes/${encodeNotePath(note.path)}`));
    const fm = detail.frontmatter;
    this.notePath.set(note.path);
    this.form.patchValue({
      name: this.nextFreeName(note.title),
      side: 'ENEMY',
      maxHp: Number(fm['hp']) || this.form.controls.maxHp.value,
      ac: fm['ac'] != null ? Number(fm['ac']) : null,
    });
  }

  // "Goblin" → "Goblin 2", wenn schon ein Goblin im Kampf ist
  private nextFreeName(base: string): string {
    const names = new Set(this.combat()?.combatants.map(c => c.name) ?? []);
    if (!names.has(base)) return base;
    let i = 2;
    while (names.has(`${base} ${i}`)) i++;
    return `${base} ${i}`;
  }

  constructor() {
    const snackBar = inject(MatSnackBar);
    this.store.errors$.pipe(takeUntilDestroyed())
      .subscribe(message => snackBar.open(message, 'OK', { duration: 5000 }));
  }

  start() { this.store.send({ type: 'start' }); }
  nextTurn() { this.store.send({ type: 'nextTurn' }); }

  end() {
    if (confirm('Kampf wirklich beenden?')) {
      this.store.send({ type: 'end' });
    }
  }

  add() {
    if (this.form.invalid) {
      return;
    }
    this.store.send({ type: 'add', ...this.form.getRawValue(), notePath: this.notePath() });
    this.form.patchValue({ name: '' });
    this.notePath.set(null);
  }

  damage(c: Combatant, amount: number) {
    if (amount > 0) this.store.send({ type: 'damage', id: c.id, amount });
  }

  heal(c: Combatant, amount: number) {
    if (amount > 0) this.store.send({ type: 'heal', id: c.id, amount });
  }

  toggleHidden(c: Combatant) { this.store.send({ type: 'setHidden', id: c.id, hidden: !c.hidden }); }
  remove(c: Combatant) { this.store.send({ type: 'remove', id: c.id }); }

  // "Vergiftet 3" → Zustand mit 3 Runden, "Vergiftet" → ohne Ablauf
  addCondition(c: Combatant, input: string) {
    const match = input.trim().match(/^(.*?)\s*(\d+)?$/);
    const name = match?.[1].trim();
    if (!name) return;
    const rounds = match?.[2] ? Number(match[2]) : null;
    this.store.send({ type: 'addCondition', id: c.id, name, rounds });
  }

  removeCondition(c: Combatant, name: string) {
    this.store.send({ type: 'removeCondition', id: c.id, name });
  }

  hpPercent(c: Combatant) { return Math.round((c.hp / c.maxHp) * 100); }

  undo() { this.store.undo(); }

  onUndoKey(event: Event) {
  const target = event.target;
  if (target instanceof Element && target.closest('input, textarea, [contenteditable]')) {
    return;   // in Eingabefeldern gehört Strg+Z dem Feld
  }
  event.preventDefault();
  this.undo();
}
}
