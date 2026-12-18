import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { LoginPage } from './login-page';
import { Auth } from '../../shared/auth';

describe('LoginPage', () => {
  let fixture: ComponentFixture<LoginPage>;
  let router: Router;
  const login = vi.fn();

  beforeEach(async () => {
    login.mockReset().mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [provideRouter([]), { provide: Auth, useValue: { login } }],
    });
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(LoginPage);
    await fixture.whenStable();
  });

  function fillIn(username: string, password: string) {
    const element: HTMLElement = fixture.nativeElement;
    for (const [name, value] of [['username', username], ['password', password]]) {
      const input = element.querySelector<HTMLInputElement>(`input[formcontrolname="${name}"]`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
  }

  it.each([
    [undefined, '/'],
    ['/graph', '/graph'],
    ['/notes/NPCs/Elsa Brandt', '/notes/NPCs/Elsa Brandt'],
    ['//boese.de', '/'],
    ['https://boese.de', '/'],
  ])('springt nach der Anmeldung mit returnUrl %s nach %s', async (returnUrl, expected) => {
    if (returnUrl) {
      fixture.componentRef.setInput('returnUrl', returnUrl);
    }
    fillIn('dm', 'geheim');

    await fixture.componentInstance.submit();

    expect(login).toHaveBeenCalledWith('dm', 'geheim');
    expect(router.navigateByUrl).toHaveBeenCalledWith(expected);
  });

  it('zeigt einen Hinweis, wenn die Sitzung abgelaufen ist', async () => {
    fixture.componentRef.setInput('expired', 'true');
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Deine Sitzung ist abgelaufen');
  });

  it('zeigt keinen Hinweis bei normaler Anmeldung', () => {
    expect(fixture.nativeElement.textContent).not.toContain('abgelaufen');
  });

  it('meldet ein falsches Passwort und bleibt auf der Seite', async () => {
    login.mockRejectedValue(new HttpErrorResponse({ status: 401 }));
    fillIn('dm', 'falsch');

    await fixture.componentInstance.submit();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Benutzername oder Passwort falsch');
    expect(router.navigateByUrl).not.toHaveBeenCalled();
  });
});
