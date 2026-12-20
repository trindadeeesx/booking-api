package com.trindade.booking.booking;

import org.junit.jupiter.api.Test;

import static com.trindade.booking.booking.BookingStatus.CANCELLED;
import static com.trindade.booking.booking.BookingStatus.COMPLETED;
import static com.trindade.booking.booking.BookingStatus.CONFIRMED;
import static com.trindade.booking.booking.BookingStatus.NO_SHOW;
import static com.trindade.booking.booking.BookingStatus.PENDING;
import static org.assertj.core.api.Assertions.assertThat;

class BookingStatusTest {

    @Test
    void followsTheDocumentedLifecycle() {
        assertThat(PENDING.next()).containsExactlyInAnyOrder(CONFIRMED, CANCELLED);
        assertThat(CONFIRMED.next()).containsExactlyInAnyOrder(COMPLETED, NO_SHOW, CANCELLED);
        assertThat(PENDING.canMoveTo(COMPLETED)).isFalse();
    }

    @Test
    void finalStatesAreFinal() {
        assertThat(COMPLETED.next()).isEmpty();
        assertThat(CANCELLED.next()).isEmpty();
        assertThat(NO_SHOW.next()).isEmpty();
    }

    @Test
    void onlyOpenBookingsHoldTheSlot() {
        assertThat(PENDING.holdsSlot()).isTrue();
        assertThat(CONFIRMED.holdsSlot()).isTrue();
        assertThat(CANCELLED.holdsSlot()).isFalse();
        assertThat(NO_SHOW.holdsSlot()).isFalse();
    }
}
