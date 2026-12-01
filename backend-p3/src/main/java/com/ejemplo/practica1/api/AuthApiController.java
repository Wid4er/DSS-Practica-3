package com.ejemplo.practica1.api;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import static com.ejemplo.practica1.api.ApiModels.IdentityResponse;

@RestController
public class AuthApiController {
    @GetMapping("/api/auth/me")
    public IdentityResponse me(Authentication identity) {
        return new IdentityResponse(identity.getName(), identity.getAuthorities().stream()
                .map(a -> a.getAuthority()).filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5)).sorted().toList());
    }
}
