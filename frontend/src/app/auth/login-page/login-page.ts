import { Component, inject, input, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Router } from '@angular/router';
import { Auth } from '../../shared/auth';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  imports: [ReactiveFormsModule, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  selector: 'app-login-page',
  styleUrl: './login-page.scss',
  templateUrl: './login-page.html',
})
export class LoginPage {
  private auth = inject(Auth);
  private router = inject(Router);

  protected form = new FormGroup({
    username: new FormControl('', { nonNullable: true, validators: Validators.required }),
    password: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });
  protected error = signal<string | null>(null);
  protected busy = signal(false);

  readonly returnUrl = input<string>();
  readonly expired = input<string>();

  async submit() {
    if (this.form.invalid || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    const { username, password } = this.form.getRawValue();
    try {
      await this.auth.login(username, password);
      await this.router.navigateByUrl(this.safeReturnUrl());
    } catch (e) {
      const status = e instanceof HttpErrorResponse ? e.status : undefined;
      if (status === 401) {
        this.error.set('Benutzername oder Passwort falsch.');
      } else if (status === 0) {
        this.error.set('Server nicht erreichbar.');
      } else {
        this.error.set('Anmeldung fehlgeschlagen.');
        console.error(e);
      }
    } finally {
      this.busy.set(false);
    }
  }

  private safeReturnUrl(): string {
    const url = this.returnUrl();
    return url && url.startsWith('/') && !url.startsWith('//') ? url : '/';
  }
}
