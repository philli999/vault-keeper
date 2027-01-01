import { challengeValue, compareChallenge } from './challenge';

describe('challengeValue', () => {
  it('rechnet Brüche in Zahlen um', () => {
    expect(challengeValue('1/8')).toBe(0.125);
    expect(challengeValue('1/4')).toBe(0.25);
    expect(challengeValue('1/2')).toBe(0.5);
    expect(challengeValue(' 1 / 2 ')).toBe(0.5);
  });

  it('nimmt Zahlen und Zahlen als Text, wie sie sind', () => {
    expect(challengeValue(0)).toBe(0);
    expect(challengeValue(3)).toBe(3);
    expect(challengeValue(0.25)).toBe(0.25);
    expect(challengeValue('30')).toBe(30);
  });

  it('ergibt NaN für Leeres und Unbekanntes', () => {
    expect(challengeValue(undefined)).toBeNaN();
    expect(challengeValue('')).toBeNaN();
    expect(challengeValue('unbekannt')).toBeNaN();
  });
});

describe('compareChallenge', () => {
  it('ordnet Herausforderungsgrade der Größe nach', () => {
    const sorted = ['30', '2', '1/2', '1', '1/8', '1/4'].sort(compareChallenge);

    expect(sorted).toEqual(['1/8', '1/4', '1/2', '1', '2', '30']);
  });

  it('stellt Unbekanntes ans Ende', () => {
    expect(['unbekannt', '1', '1/4'].sort(compareChallenge)).toEqual(['1/4', '1', 'unbekannt']);
  });
});
