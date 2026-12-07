import { splitSnippet } from './snippet';

describe('splitSnippet', () => {
  it('trennt Text und Fundstelle', () => {
    expect(splitSnippet('Die alte «Mühle» am Fluss')).toEqual([
      { text: 'Die alte ', hit: false },
      { text: 'Mühle', hit: true },
      { text: ' am Fluss', hit: false },
    ]);
  });

  it('lässt keinen leeren Teil am Anfang', () => {
    expect(splitSnippet('«Dornbach» liegt')).toEqual([
      { text: 'Dornbach', hit: true },
      { text: ' liegt', hit: false },
    ]);
  });

  it('liefert ohne Fundstelle einen Teil', () => {
    expect(splitSnippet('kein Treffer')).toEqual([
      { text: 'kein Treffer', hit: false },
    ]);
  });
});
