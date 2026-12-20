package com.trindade.booking.web;

import com.trindade.booking.shared.BusinessRuleException;
import com.trindade.booking.user.Role;
import com.trindade.booking.user.UserService;
import com.trindade.booking.web.Dtos.CreateUserRequest;
import com.trindade.booking.web.Dtos.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Team", description = "Staff and admin accounts. ADMIN only.")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
class UserController {

    private final UserService users;

    @Operation(summary = "Add a staff member or admin")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse create(@RequestBody @Valid CreateUserRequest request) {
        if (request.role() == Role.CUSTOMER) {
            throw new BusinessRuleException("INVALID_ROLE", "Customers sign up through /auth/register");
        }
        return UserResponse.of(users.create(request.name(), request.email(), request.password(), request.role()));
    }
}
