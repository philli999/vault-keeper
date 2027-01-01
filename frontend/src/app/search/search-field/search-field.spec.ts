import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Component } from '@angular/core';
import { SearchField } from './search-field';

@Component({ template: '' })
class Empty {}

describe('SearchField', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: '**', component: Empty }])],
    });
  });

  function create(autofocus = false) {
    const fixture = TestBed.createComponent(SearchField);
    fixture.componentRef.setInput('autofocus', autofocus);
    document.body.appendChild(fixture.nativeElement);
    return fixture;
  }

  it('übernimmt den Suchtext aus der Adresse', async () => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/search?q=Goblin');

    const fixture = create();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('input').value).toBe('Goblin');
  });

  it('setzt den Cursor ins Feld, wenn autofocus gesetzt ist', async () => {
    const fixture = create(true);
    await fixture.whenStable();

    expect(document.activeElement).toBe(fixture.nativeElement.querySelector('input'));
    fixture.nativeElement.remove();
  });

  it('setzt den Cursor ohne autofocus nicht', async () => {
    const fixture = create(false);
    await fixture.whenStable();

    expect(document.activeElement).not.toBe(fixture.nativeElement.querySelector('input'));
    fixture.nativeElement.remove();
  });

  it('meldet Escape im Feld', async () => {
    const fixture = create();
    let dismissed = 0;
    fixture.componentInstance.dismiss.subscribe(() => dismissed++);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('input').dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));

    expect(dismissed).toBe(1);
    fixture.nativeElement.remove();
  });

  it('sucht nach einer kurzen Pause, aber erst ab zwei Zeichen', async () => {
    vi.useFakeTimers();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = create();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');

    input.value = 'G';
    input.dispatchEvent(new Event('input'));
    vi.advanceTimersByTime(300);
    expect(navigate).not.toHaveBeenCalled();

    input.value = 'Gob';
    input.dispatchEvent(new Event('input'));
    vi.advanceTimersByTime(300);
    expect(navigate).toHaveBeenCalledWith(['/search'], { queryParams: { q: 'Gob' } });

    vi.useRealTimers();
    fixture.nativeElement.remove();
  });
});
