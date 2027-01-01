import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { NoteView } from './note-view';
import { NoteDetail } from '../note.model';

const ELSA: NoteDetail = {
  path: 'NPCs/Elsa Brandt.md',
  title: 'Elsa Brandt',
  category: 'npc',
  frontmatter: { category: 'npc', role: 'Hauptfrau der Stadtwache', attitude: 'hostile', location: '[[Dornbach]]' },
  tags: [],
  html: '<h2 id="geschichte">Geschichte</h2><p>Lebt in <a href="/notes/Orte/Dornbach">Dornbach</a>. '
      + '<a href="https://example.com">Außen</a></p><h2 id="wachen">Wachen</h2>',
  links: [{ target: 'Dornbach', displayText: null, targetPath: 'Orte/Dornbach.md', field: 'location' }],
  backlinks: [{ path: 'NPCs/Harbin Oster.md', title: 'Harbin Oster' }],
  embeds: [],
  toc: [
    { level: 2, text: 'Geschichte', id: 'geschichte' },
    { level: 2, text: 'Wachen', id: 'wachen' },
  ],
  issues: [],
};

describe('NoteView', () => {
  let fixture: ComponentFixture<NoteView>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [NoteView], providers: [provideRouter([])] });
    fixture = TestBed.createComponent(NoteView);
  });

  async function show(note: NoteDetail, compact = false) {
    fixture.componentRef.setInput('note', note);
    fixture.componentRef.setInput('compact', compact);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('zeigt den Text der Notiz mit den IDs der Überschriften', async () => {
    const el = await show(ELSA);

    expect(el.querySelector('.note-body')?.textContent).toContain('Lebt in Dornbach');
    expect(el.querySelector('.note-body h2')?.id).toBe('geschichte');
  });

  it('zeigt die Felder der Frontmatter übersetzt in der Infobox', async () => {
    const el = await show(ELSA);

    const infobox = el.querySelector('.infobox')!;
    expect(infobox.querySelector('mat-card-subtitle')?.textContent).toContain('NPC');
    expect(infobox.querySelector('dl')?.textContent).toContain('Hauptfrau der Stadtwache');
    expect(infobox.querySelector('dl')?.textContent).toContain('feindselig');
    expect(infobox.querySelector<HTMLAnchorElement>('dd a')?.getAttribute('href')).toBe('/notes/Orte/Dornbach');
  });

  it('zeigt Backlinks und Inhaltsverzeichnis in der vollen Ansicht', async () => {
    const el = await show(ELSA);

    expect(el.textContent).toContain('Verweise auf diese Notiz');
    expect(el.textContent).toContain('Harbin Oster');
    expect(el.querySelectorAll('.toc button')).toHaveLength(2);
  });

  it('lässt Backlinks und Inhaltsverzeichnis im kompakten Modus weg, die Infobox nicht', async () => {
    const el = await show(ELSA, true);

    expect(fixture.nativeElement.classList).toContain('compact');
    expect(el.textContent).not.toContain('Verweise auf diese Notiz');
    expect(el.querySelector('.toc')).toBeNull();
    expect(el.querySelector('.infobox')).not.toBeNull();
  });

  it('zeigt ohne Felder und Inhaltsverzeichnis keine Seitenspalte', async () => {
    const el = await show({ ...ELSA, frontmatter: { category: 'npc' }, toc: [] });

    expect(el.querySelector('aside')).toBeNull();
  });

  it('meldet einen Klick auf einen Wikilink, statt selbst zu navigieren', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl');
    const clicks: string[] = [];
    fixture.componentInstance.linkClick.subscribe(href => clicks.push(href));
    const el = await show(ELSA);

    const event = new MouseEvent('click', { bubbles: true, cancelable: true, button: 0 });
    el.querySelector('.note-body a[href="/notes/Orte/Dornbach"]')!.dispatchEvent(event);

    expect(clicks).toEqual(['/notes/Orte/Dornbach']);
    expect(event.defaultPrevented).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('lässt Strg-Klick und Links nach außen in Ruhe', async () => {
    const clicks: string[] = [];
    fixture.componentInstance.linkClick.subscribe(href => clicks.push(href));
    const el = await show(ELSA);

    const ctrl = new MouseEvent('click', { bubbles: true, cancelable: true, button: 0, ctrlKey: true });
    el.querySelector('.note-body a[href="/notes/Orte/Dornbach"]')!.dispatchEvent(ctrl);
    const outside = new MouseEvent('click', { bubbles: true, cancelable: true, button: 0 });
    el.querySelector('.note-body a[href="https://example.com"]')!.dispatchEvent(outside);

    expect(clicks).toEqual([]);
    expect(ctrl.defaultPrevented).toBe(false);
    expect(outside.defaultPrevented).toBe(false);
  });

  it('springt über das Inhaltsverzeichnis zur Überschrift', async () => {
    const scroll = vi.fn();
    Element.prototype.scrollIntoView = scroll;
    const el = await show(ELSA);

    el.querySelectorAll<HTMLButtonElement>('.toc button')[1].click();
    await fixture.whenStable();

    expect(scroll).toHaveBeenCalled();
    expect(TestBed.inject(Router).url).toBe('/#wachen');
  });

  it('zeigt den Warnungskasten nur mit Warnungen', async () => {
    let el = await show(ELSA);
    expect(el.querySelector('.note-issues')).toBeNull();

    el = await show({ ...ELSA, issues: [
      { path: ELSA.path, title: ELSA.title, severity: 'ERROR', message: 'YAML ungültig in Zeile 3' },
    ] });
    const box = el.querySelector('.note-issues');
    expect(box?.textContent).toContain('YAML ungültig in Zeile 3');
    expect(box?.classList).toContain('has-errors');
  });
});
