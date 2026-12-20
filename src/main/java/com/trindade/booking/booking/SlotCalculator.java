package com.trindade.booking.booking;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure function that lists free start times on a day. Kept free of Spring and the database so
 * the rules (windows, duration, step, notice, busy periods, time zone) are unit-tested directly.
 */
public final class SlotCalculator {

    public record Window(LocalTime opensAt, LocalTime closesAt) {
    }

    public record Period(Instant start, Instant end) {
        boolean overlaps(Instant otherStart, Instant otherEnd) {
            return start.isBefore(otherEnd) && otherStart.isBefore(end);
        }
    }

    private SlotCalculator() {
    }

    /**
     * @param notBefore the earliest start allowed (now plus the minimum notice)
     * @return start instants where a booking of {@code duration} fits entirely inside a window,
     * overlaps no busy period and starts at or after {@code notBefore}
     */
    public static List<Instant> freeStarts(LocalDate date, ZoneId zone, List<Window> windows, Duration duration,
                                           Duration step, List<Period> busy, Instant notBefore) {
        List<Instant> free = new ArrayList<>();
        for (Window window : windows) {
            Instant windowEnd = date.atTime(window.closesAt()).atZone(zone).toInstant();
            for (Instant start = date.atTime(window.opensAt()).atZone(zone).toInstant();
                 !start.plus(duration).isAfter(windowEnd);
                 start = start.plus(step)) {
                Instant end = start.plus(duration);
                Instant candidate = start;
                if (!candidate.isBefore(notBefore) && busy.stream().noneMatch(p -> p.overlaps(candidate, end))) {
                    free.add(candidate);
                }
            }
        }
        return free;
    }

    /** True when [start, start + duration) lies entirely inside one window of a single local day. */
    public static boolean fitsInWindows(Instant start, Duration duration, ZoneId zone, List<Window> windows) {
        var localStart = start.atZone(zone);
        var localEnd = start.plus(duration).atZone(zone);
        if (!localStart.toLocalDate().equals(localEnd.toLocalDate())) {
            return false;
        }
        return windows.stream().anyMatch(w -> !localStart.toLocalTime().isBefore(w.opensAt())
                && !localEnd.toLocalTime().isAfter(w.closesAt()));
    }
}
