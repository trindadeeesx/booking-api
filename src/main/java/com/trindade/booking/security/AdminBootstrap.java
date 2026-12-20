package com.trindade.booking.security;

import com.trindade.booking.user.Role;
import com.trindade.booking.user.UserRepository;
import com.trindade.booking.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the first admin from configuration, so a fresh install can be managed. */
@Slf4j
@Component
@RequiredArgsConstructor
class AdminBootstrap implements ApplicationRunner {

    private final UserRepository users;
    private final UserService userService;

    @Value("${booking.bootstrap.admin-email:}")
    private String email;

    @Value("${booking.bootstrap.admin-password:}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank() || users.findByEmailIgnoreCase(email).isPresent()) {
            return;
        }
        userService.create("Administrator", email, password, Role.ADMIN);
        log.info("Created the bootstrap admin {}", email);
    }
}
