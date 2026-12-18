import { TestBed } from '@angular/core/testing';
import { HttpClient, HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { sessionExpiredInterceptor } from './session-interceptor';
import { Auth } from './auth';

describe('sessionExpiredInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let router: Router;
  const isDm = signal(true);
  const clear = vi.fn();

  beforeEach(() => {
    isDm.set(true);
    clear.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([sessionExpiredInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: Auth, useValue: { isDm, clear } },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  afterEach(() => httpMock.verify());

  /** Schickt eine Anfrage, beantwortet sie mit einem Fehler und liefert den Fehler zurück. */
  function failing(url: string, status: number, method: 'GET' | 'POST' = 'GET') {
    const request = method === 'GET' ? http.get(url) : http.post(url, null);
    const result = firstValueFrom(request).catch(e => e);
    httpMock.expectOne(url).flush('Fehler', { status, statusText: 'Fehler' });
    return result;
  }

  it('leitet bei 401 zur Anmeldung um und vergisst den alten Stand', async () => {
    await failing('/api/notes', 401);

    expect(clear).toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/', expired: true } });
  });

  it('leitet bei falschem Passwort nicht um', async () => {
    await failing('/api/login', 401, 'POST');

    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('leitet nicht um, wenn niemand angemeldet war', async () => {
    isDm.set(false);

    await failing('/api/notes', 401);

    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('leitet bei anderen Fehlern nicht um', async () => {
    await failing('/api/notes', 500);

    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('gibt den Fehler trotzdem an den Aufrufer weiter', async () => {
    const error = await failing('/api/notes', 401);

    expect(error).toBeInstanceOf(HttpErrorResponse);
    expect(error.status).toBe(401);
  });
});
