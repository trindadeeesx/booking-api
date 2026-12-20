package com.trindade.booking.booking;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of a booking.
 * <pre>
 * PENDING ──confirm──▶ CONFIRMED ──complete──▶ COMPLETED
 *    │                    │  └──────no-show──▶ NO_SHOW
 *    └──────cancel────────┴─────cancel──────▶ CANCELLED
 * </pre>
 * Only PENDING and CONFIRMED hold the time slot (see the exclusion constraint).
 */
public enum BookingStatus {
    PENDING, CONFIRMED, COMPLETED, CANCELLED, NO_SHOW;

    public Set<BookingStatus> next() {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(COMPLETED, NO_SHOW, CANCELLED);
            case COMPLETED, CANCELLED, NO_SHOW -> EnumSet.noneOf(BookingStatus.class);
        };
    }

    public boolean canMoveTo(BookingStatus target) {
        return next().contains(target);
    }

    public boolean holdsSlot() {
        return this == PENDING || this == CONFIRMED;
    }
}
