package com.trindade.booking.booking;

import com.trindade.booking.user.Role;

import java.util.UUID;

/** Who is calling: the rules depend on it (customers only see and cancel their own bookings). */
public record Actor(UUID userId, Role role) {
}
