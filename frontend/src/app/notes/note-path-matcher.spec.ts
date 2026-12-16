import { UrlSegment } from '@angular/router';
import { notePathMatcher, noteUrl } from './note-path-matcher';

const segments = (...paths: string[]) => paths.map(p => new UrlSegment(p, {}));

describe('notePathMatcher', () => {
  it('hängt .md an den Pfad an', () => {
    const result = notePathMatcher(segments('notes', 'NPCs', 'Elsa Brandt'));

    expect(result?.posParams?.['path'].path).toBe('NPCs/Elsa Brandt.md');
  });

  it('akzeptiert alte Adressen mit .md', () => {
    const result = notePathMatcher(segments('notes', 'NPCs', 'Elsa Brandt.md'));

    expect(result?.posParams?.['path'].path).toBe('NPCs/Elsa Brandt.md');
  });

  it('passt nicht auf andere Adressen', () => {
    expect(notePathMatcher(segments('notes'))).toBeNull();
    expect(notePathMatcher(segments('search', 'x'))).toBeNull();
  });
});

describe('noteUrl', () => {
  it('lässt .md weg', () => {
    expect(noteUrl('Monster/Aschewolf.md')).toBe('/notes/Monster/Aschewolf');
  });

  it('lässt .md mitten im Namen stehen', () => {
    expect(noteUrl('Notizen/readme.md-Entwurf.md')).toBe('/notes/Notizen/readme.md-Entwurf');
  });
});
