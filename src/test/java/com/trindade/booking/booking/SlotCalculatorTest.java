package com.trindade.booking.booking;

import com.trindade.booking.booking.SlotCalculator.Period;
import com.trindade.booking.booking.SlotCalculator.Window;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SlotCalculatorTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate MONDAY = LocalDate.of(2030, 1, 7);
    private static final List<Window> MORNING_AND_AFTERNOON = List.of(
            new Window(LocalTime.of(9, 0), LocalTime.of(10, 0)),
            new Window(LocalTime.of(13, 0), LocalTime.of(14, 0)));

    private static Instant at(int hour, int minute) {
        return MONDAY.atTime(hour, minute).atZone(ZONE).toInstant();
    }

    private static List<Instant> free(List<Period> busy, Instant notBefore) {
        return SlotCalculator.freeStarts(MONDAY, ZONE, MORNING_AND_AFTERNOON, Duration.ofMinutes(30),
                Duration.ofMinutes(15), busy, notBefore);
    }

    @Test
    void offersEveryStepWhereTheServiceFitsInsideAWindow() {
        assertThat(free(List.of(), at(0, 0))).containsExactly(
                at(9, 0), at(9, 15), at(9, 30),
                at(13, 0), at(13, 15), at(13, 30));
    }

    @Test
    void skipsStartsThatWouldOverlapABooking() {
        var busy = List.of(new Period(at(9, 15), at(9, 45)));
        // 09:00 would end at 09:30 (overlaps); 09:30 overlaps until 09:45.
        assertThat(free(busy, at(0, 0))).containsExactly(at(13, 0), at(13, 15), at(13, 30));
    }

    @Test
    void allowsBackToBackBookings() {
        var busy = List.of(new Period(at(9, 0), at(9, 30)));
        assertThat(free(busy, at(0, 0))).startsWith(at(9, 30));
    }

    @Test
    void respectsTheMinimumNotice() {
        assertThat(free(List.of(), at(9, 20))).containsExactly(at(9, 30), at(13, 0), at(13, 15), at(13, 30));
    }

    @Test
    void checksThatARequestedTimeFitsInOneWindow() {
        Duration halfHour = Duration.ofMinutes(30);
        assertThat(SlotCalculator.fitsInWindows(at(9, 30), halfHour, ZONE, MORNING_AND_AFTERNOON)).isTrue();
        assertThat(SlotCalculator.fitsInWindows(at(9, 45), halfHour, ZONE, MORNING_AND_AFTERNOON)).isFalse();
        assertThat(SlotCalculator.fitsInWindows(at(12, 0), halfHour, ZONE, MORNING_AND_AFTERNOON)).isFalse();
    }
}
