import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Csrf, csrfInterceptor } from './csrf';

describe('csrfInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([csrfInterceptor])), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    TestBed.inject(Csrf).token.set({ headerName: 'X-CSRF-TOKEN', token: 'abc' });
  });

  afterEach(() => httpMock.verify());

  it('schickt das Token bei POST mit', () => {
    http.post('/api/login', null).subscribe();

    expect(httpMock.expectOne('/api/login').request.headers.get('X-CSRF-TOKEN')).toBe('abc');
  });

  it('schickt bei GET kein Token mit', () => {
    http.get('/api/notes').subscribe();

    expect(httpMock.expectOne('/api/notes').request.headers.has('X-CSRF-TOKEN')).toBe(false);
  });
});
