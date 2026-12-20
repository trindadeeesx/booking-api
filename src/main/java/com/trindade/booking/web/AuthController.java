package com.trindade.booking.web;

import com.trindade.booking.security.AuthService;
import com.trindade.booking.web.Dtos.LoginRequest;
import com.trindade.booking.web.Dtos.RegisterRequest;
import com.trindade.booking.web.Dtos.TokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "Customer sign-up and log in for everyone.")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
class AuthController {

    private final AuthService auth;

    @Operation(summary = "Sign up as a customer")
    @SecurityRequirements
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    TokenResponse register(@RequestBody @Valid RegisterRequest request) {
        var token = auth.register(request.name(), request.email(), request.password());
        return new TokenResponse(token.token(), token.expiresAt());
    }

    @Operation(summary = "Log in", description = "Returns a JWT whose `role` claim is CUSTOMER, STAFF or ADMIN.")
    @SecurityRequirements
    @PostMapping("/login")
    TokenResponse login(@RequestBody @Valid LoginRequest request) {
        var token = auth.login(request.email(), request.password());
        return new TokenResponse(token.token(), token.expiresAt());
    }
}
