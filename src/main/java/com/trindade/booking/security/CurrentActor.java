package com.trindade.booking.security;

import com.trindade.booking.booking.Actor;
import com.trindade.booking.user.Role;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public final class CurrentActor {

    private CurrentActor() {
    }

    public static Actor of(Jwt jwt) {
        return new Actor(UUID.fromString(jwt.getSubject()), Role.valueOf(jwt.getClaimAsString(SecurityConfig.ROLE_CLAIM)));
    }
}
