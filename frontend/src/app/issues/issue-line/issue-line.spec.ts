import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { IssueLine } from './issue-line';
import { Issue } from '../issue.model';

const KALIBRUM: Issue = {
  path: 'Gegenstände/Kalibrum.md',
  title: 'Kalibrum',
  severity: 'WARNING',
  message: 'Pflichtfeld kind fehlt (item)',
};

describe('IssueLine', () => {
  let fixture: ComponentFixture<IssueLine>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [IssueLine],
      providers: [provideRouter([])],
    });
    fixture = TestBed.createComponent(IssueLine);
  });

  async function show(issue: Issue, showTitle?: boolean) {
    fixture.componentRef.setInput('issue', issue);
    if (showTitle !== undefined) {
      fixture.componentRef.setInput('showTitle', showTitle);
    }
    await fixture.whenStable();
  }

  it('zeigt Symbol, Titel als Link und Meldung', async () => {
    await show(KALIBRUM);

    const host: HTMLElement = fixture.nativeElement;
    expect(host.querySelector('mat-icon')?.textContent).toBe('warning');
    expect(host.querySelector('a')?.textContent).toBe('Kalibrum');
    expect(host.querySelector('a')?.getAttribute('href')).toContain('Kalibrum');
    expect(host.querySelector('.message')?.textContent).toBe('Pflichtfeld kind fehlt (item)');
  });

  it('setzt die Schwere als Klasse am Element', async () => {
    await show({ ...KALIBRUM, severity: 'ERROR' });

    expect(fixture.nativeElement.classList).toContain('error');
    expect(fixture.nativeElement.querySelector('mat-icon')?.textContent).toBe('error');
  });

  it('lässt den Titel weg, wenn showTitle aus ist', async () => {
    await show(KALIBRUM, false);

    expect(fixture.nativeElement.querySelector('a')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Pflichtfeld kind fehlt');
  });

  it('zeigt keinen Link für Warnungen ohne Pfad', async () => {
    await show({ path: null, title: null, severity: 'WARNING', message: 'Name Greta ist mehrfach vergeben' });

    expect(fixture.nativeElement.querySelector('a')).toBeNull();
  });
});
