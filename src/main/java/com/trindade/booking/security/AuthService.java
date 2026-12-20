package com.trindade.booking.security;

import com.trindade.booking.user.Role;
import com.trindade.booking.user.User;
import com.trindade.booking.user.UserRepository;
import com.trindade.booking.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;

    /** Public sign-up always creates a customer; staff accounts are created by an admin. */
    @Transactional
    public TokenService.IssuedToken register(String name, String email, String password) {
        return tokens.issue(userService.create(name, email, password, Role.CUSTOMER));
    }

    @Transactional(readOnly = true)
    public TokenService.IssuedToken login(String email, String password) {
        User user = users.findByEmailIgnoreCase(email)
                .filter(u -> passwordEncoder.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid e-mail or password"));
        return tokens.issue(user);
    }
}
