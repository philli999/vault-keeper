import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AreaCell } from './area-cell';
import { Column } from '../area.model';

const col = (field: string, type: Column['type']): Column => ({ field, label: field, type, filterable: false });

describe('AreaCell', () => {
  let fixture: ComponentFixture<AreaCell>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [AreaCell], providers: [provideRouter([])] });
    fixture = TestBed.createComponent(AreaCell);
  });

  async function show(value: unknown, column: Column, category = 'npc') {
    fixture.componentRef.setInput('value', value);
    fixture.componentRef.setInput('column', column);
    fixture.componentRef.setInput('category', category);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('zeigt einen aufgelösten Link als Link', async () => {
    const el = await show({ text: 'Dornbach', path: 'Orte/Dornbach.md' }, col('location', 'LINK'));

    const a = el.querySelector('a');
    expect(a?.textContent).toBe('Dornbach');
    expect(a?.getAttribute('href')).toBe('/notes/Orte/Dornbach');
  });

  it('zeigt einen Link ohne Pfad nur als Text', async () => {
    const el = await show({ text: 'Nirgendwo', path: null }, col('location', 'LINK'));

    expect(el.querySelector('a')).toBeNull();
    expect(el.textContent).toContain('Nirgendwo');
  });

  it('trennt mehrere Links mit Komma', async () => {
    const el = await show([{ text: 'A', path: 'a.md' }, { text: 'B', path: null }], col('npcs', 'LINK'));

    expect(el.querySelectorAll('a')).toHaveLength(1);
    expect(el.textContent?.replace(/\s+/g, ' ').trim()).toBe('A , B');
  });

  it('zeigt bei true ein Häkchen, bei false nichts', async () => {
    let el = await show(true, col('ritual', 'BOOLEAN'), 'spell');
    expect(el.querySelector('mat-icon')?.textContent).toBe('check');

    el = await show(false, col('ritual', 'BOOLEAN'), 'spell');
    expect(el.querySelector('mat-icon')).toBeNull();
  });

  it('übersetzt Codes', async () => {
    const el = await show('hostile', col('attitude', 'CODE'));

    expect(el.textContent?.trim()).toBe('feindselig');
  });

  it('bleibt bei einem fehlenden Wert leer', async () => {
    const el = await show(undefined, col('role', 'TEXT'));

    expect(el.textContent?.trim()).toBe('');
  });
});
