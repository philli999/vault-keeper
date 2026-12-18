import { HttpInterceptorFn, HttpErrorResponse } from "@angular/common/http";
import { inject } from "@angular/core";
import { Router } from "@angular/router";
import { catchError, throwError } from "rxjs";
import { Auth } from "./auth";

export const sessionExpiredInterceptor: HttpInterceptorFn = (req, next) => {
    const auth = inject(Auth);
    const router = inject(Router);

    return next(req).pipe(
        catchError((error: unknown) => {
            if (error instanceof HttpErrorResponse
                && error.status === 401
                && req.url !== '/api/login'
                && auth.isDm()
                && !router.url.startsWith('/login')) {
                auth.clear();
                router.navigate(['/login'], { queryParams: { returnUrl: router.url, expired: true } });
            }
            return throwError(() => error);
        }),
    );
};
