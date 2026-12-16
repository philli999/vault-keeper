import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { CanMatchFn, provideRouter, Route, Router, UrlTree } from '@angular/router';
import { Auth, dmGuard } from './auth';

describe('dmGuard', () => {
  const isDm = signal(false);

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: Auth, useValue: { isDm } }],
    });
  });

  const runGuard = () => TestBed.runInInjectionContext(() => dmGuard({} as Route, [], {} as Parameters<CanMatchFn>[2]));

  it('lässt den Spielleiter durch', () => {
    isDm.set(true);

    expect(runGuard()).toBe(true);
  });

  it('schickt alle anderen zum Login', () => {
    isDm.set(false);

    const result = runGuard();

    expect(result).toBeInstanceOf(UrlTree);
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/login');
  });
});
