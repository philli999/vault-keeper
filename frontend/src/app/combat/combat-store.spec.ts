import { newer } from './combat-store';

describe('newer', () => {
  const v = (version: number) => ({ version });

  it('nimmt den neuen Stand, wenn es noch keinen gibt', () => {
    expect(newer(undefined, v(1))).toEqual(v(1));
  });

  it('nimmt den neuen Stand, wenn er eine höhere Version hat', () => {
    expect(newer(v(1), v(2))).toEqual(v(2));
  });

  it('behält den alten Stand bei gleicher oder niedrigerer Version', () => {
    const current = v(5);
    expect(newer(current, v(5))).toBe(current);
    expect(newer(current, v(4))).toBe(current);
  });
});
