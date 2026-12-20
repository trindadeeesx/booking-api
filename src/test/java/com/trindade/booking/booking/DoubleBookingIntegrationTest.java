package com.trindade.booking.booking;

import com.trindade.booking.catalog.BookableService;
import com.trindade.booking.catalog.Resource;
import com.trindade.booking.shared.ConflictException;
import com.trindade.booking.support.BookingFixture;
import com.trindade.booking.support.IntegrationTest;
import com.trindade.booking.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.trindade.booking.support.BookingFixture.at;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
class DoubleBookingIntegrationTest {

    private static final LocalDate MONDAY = LocalDate.of(2030, 1, 7);

    @Autowired BookingService bookings;
    @Autowired BookingFixture fixture;
    @Autowired MutableClock clock;

    private Resource barber;
    private BookableService haircut;

    @BeforeEach
    void setUp() {
        clock.set(BookingFixture.MONDAY_8AM);
        barber = fixture.professional();
        haircut = fixture.haircut();
    }

    @Test
    void manyCustomersRacingForTheSameSlotOnlyOneGetsIt() throws Exception {
        int customers = 20;
        List<Actor> actors = new ArrayList<>();
        for (int i = 0; i < customers; i++) {
            actors.add(fixture.customer());
        }

        List<Throwable> errors = race(customers, i -> () ->
                bookings.book(actors.get(i), barber.getId(), haircut.getId(), at(10, 0), null));

        assertThat(errors).filteredOn(e -> e == null).hasSize(1);
        assertThat(errors).filteredOn(e -> e != null).hasSize(customers - 1)
                .allSatisfy(e -> assertThat(e).isInstanceOf(ConflictException.class)
                        .extracting("code").isEqualTo("SLOT_TAKEN"));
        assertThat(bookings.availability(barber.getId(), haircut.getId(), MONDAY)).doesNotContain(at(10, 0));
    }

    @Test
    void anOverlappingStartIsRejectedButBackToBackIsFine() {
        bookings.book(fixture.customer(), barber.getId(), haircut.getId(), at(10, 0), null);

        assertThatThrownBy(() -> bookings.book(fixture.customer(), barber.getId(), haircut.getId(), at(10, 15), null))
                .extracting("code").isEqualTo("SLOT_TAKEN");
        assertThat(bookings.book(fixture.customer(), barber.getId(), haircut.getId(), at(10, 30), null).getStatus())
                .isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void cancellingFreesTheSlot() {
        Actor customer = fixture.customer();
        Booking booking = bookings.book(customer, barber.getId(), haircut.getId(), at(15, 0), null);

        bookings.transition(customer, booking.getId(), BookingStatus.CANCELLED);

        assertThat(bookings.availability(barber.getId(), haircut.getId(), MONDAY)).contains(at(15, 0));
        assertThat(bookings.book(fixture.customer(), barber.getId(), haircut.getId(), at(15, 0), null)).isNotNull();
    }

    @Test
    void differentProfessionalsCanBeBookedAtTheSameTime() {
        Resource otherBarber = fixture.professional();
        bookings.book(fixture.customer(), barber.getId(), haircut.getId(), at(16, 0), null);

        assertThat(bookings.book(fixture.customer(), otherBarber.getId(), haircut.getId(), at(16, 0), null)).isNotNull();
    }

    @Test
    void bookingsMustRespectHoursAndNotice() {
        assertThatThrownBy(() -> bookings.book(fixture.customer(), barber.getId(), haircut.getId(), at(12, 0), null))
                .extracting("code").isEqualTo("OUTSIDE_WORKING_HOURS");
        assertThatThrownBy(() -> bookings.book(fixture.customer(), barber.getId(), haircut.getId(), at(8, 30), null))
                .extracting("code").isEqualTo("TOO_LATE_TO_BOOK");
    }

    private static List<Throwable> race(int tasks, java.util.function.IntFunction<Callable<?>> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Throwable>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                Callable<?> callable = task.apply(i);
                futures.add(pool.submit(() -> {
                    start.await();
                    try {
                        callable.call();
                        return null;
                    } catch (Exception e) {
                        return e;
                    }
                }));
            }
            start.countDown();
            List<Throwable> results = new ArrayList<>();
            for (Future<Throwable> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}
