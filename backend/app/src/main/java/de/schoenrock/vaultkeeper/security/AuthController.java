package de.schoenrock.vaultkeeper.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AuthController {

    record Me(String name, boolean dm) {}

    @GetMapping("/api/csrf")
    CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/api/me")
    Me me(Authentication authentication) {
        boolean loggedIn = authentication != null
                && !(authentication instanceof AnonymousAuthenticationToken);
        return loggedIn ? new Me(authentication.getName(), true) : new Me(null, false);
    }
}
