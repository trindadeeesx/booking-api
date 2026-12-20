package com.trindade.booking.user;

public enum Role {
    /** Books and cancels their own appointments. */
    CUSTOMER,
    /** Runs the agenda: confirms, completes and marks no-shows. */
    STAFF,
    /** Everything staff can do, plus the catalog, opening hours and team. */
    ADMIN;

    public boolean isStaff() {
        return this == STAFF || this == ADMIN;
    }
}
