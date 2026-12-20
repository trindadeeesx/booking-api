package com.trindade.booking.user;

import com.trindade.booking.shared.ConflictException;
import com.trindade.booking.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public User create(String name, String email, String password, Role role) {
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new ConflictException("EMAIL_IN_USE", "There is already an account with this e-mail");
        }
        return users.save(User.create(name.strip(), email.strip(), passwordEncoder.encode(password), role, clock.instant()));
    }

    @Transactional(readOnly = true)
    public User get(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User " + id + " not found"));
    }
}
