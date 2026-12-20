package com.trindade.booking.booking;

import com.trindade.booking.catalog.BookableService;
import com.trindade.booking.catalog.CatalogService;
import com.trindade.booking.catalog.WorkingHoursRepository;
import com.trindade.booking.config.BookingProperties;
import com.trindade.booking.shared.BusinessRuleException;
import com.trindade.booking.shared.ConflictException;
import com.trindade.booking.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    /** PostgreSQL error raised by an exclusion constraint. */
    private static final String EXCLUSION_VIOLATION = "23P01";

    private final BookingRepository bookings;
    private final CatalogService catalog;
    private final WorkingHoursRepository workingHours;
    private final BookingProperties properties;
    private final Clock clock;

    /** Start times still free for {@code serviceId} with {@code resourceId} on a local date. */
    @Transactional(readOnly = true)
    public List<Instant> availability(UUID resourceId, UUID serviceId, LocalDate date) {
        catalog.resource(resourceId);
        BookableService service = catalog.service(serviceId);
        Instant dayStart = date.atStartOfDay(properties.zone()).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(properties.zone()).toInstant();
        List<SlotCalculator.Period> busy = bookings.findHoldingSlot(resourceId, dayStart, dayEnd).stream()
                .map(b -> new SlotCalculator.Period(b.getStartsAt(), b.getEndsAt()))
                .toList();
        return SlotCalculator.freeStarts(date, properties.zone(), windows(resourceId, date), service.duration(),
                properties.slotStep(), busy, earliestStart());
    }

    /**
     * Books a slot. The checks here give clear errors; the exclusion constraint is what makes
     * double booking impossible when two requests for the same slot arrive together.
     */
    @Transactional
    public Booking book(Actor actor, UUID resourceId, UUID serviceId, Instant startsAt, String note) {
        catalog.resource(resourceId);
        BookableService service = catalog.service(serviceId);
        if (startsAt.isBefore(earliestStart())) {
            throw new BusinessRuleException("TOO_LATE_TO_BOOK",
                    "Bookings must be made at least " + properties.minimumNotice().toMinutes() + " minutes ahead");
        }
        LocalDate date = startsAt.atZone(properties.zone()).toLocalDate();
        if (!SlotCalculator.fitsInWindows(startsAt, service.duration(), properties.zone(), windows(resourceId, date))) {
            throw new BusinessRuleException("OUTSIDE_WORKING_HOURS", "The requested time is outside the working hours");
        }
        Booking booking = Booking.request(actor.userId(), resourceId, serviceId, startsAt,
                startsAt.plus(service.duration()), note, clock.instant());
        try {
            return bookings.saveAndFlush(booking);
        } catch (DataIntegrityViolationException e) {
            if (EXCLUSION_VIOLATION.equals(sqlState(e))) {
                throw new ConflictException("SLOT_TAKEN", "This time slot was just booked by someone else");
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Booking get(Actor actor, UUID id) {
        return visible(actor, id);
    }

    @Transactional(readOnly = true)
    public Page<Booking> mine(Actor actor, Pageable pageable) {
        return bookings.findByCustomerIdOrderByStartsAtDesc(actor.userId(), pageable);
    }

    /** Staff agenda for a local date, optionally for one resource. */
    @Transactional(readOnly = true)
    public Page<Booking> agenda(LocalDate date, UUID resourceId, Pageable pageable) {
        Instant from = date.atStartOfDay(properties.zone()).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(properties.zone()).toInstant();
        return resourceId == null
                ? bookings.findAgenda(from, to, pageable)
                : bookings.findAgendaOfResource(resourceId, from, to, pageable);
    }

    /**
     * Moves a booking through its lifecycle. Customers may only cancel their own bookings, and
     * only until the cancellation notice; everything else is for staff.
     */
    @Transactional
    public Booking transition(Actor actor, UUID id, BookingStatus target) {
        Booking booking = visible(actor, id);
        Instant now = clock.instant();
        if (!actor.role().isStaff()) {
            if (target != BookingStatus.CANCELLED) {
                throw new AccessDeniedException("Only staff can mark a booking as " + target);
            }
            if (now.isAfter(booking.getStartsAt().minus(properties.cancellationNotice()))) {
                throw new BusinessRuleException("TOO_LATE_TO_CANCEL", "Bookings can be cancelled up to "
                        + properties.cancellationNotice().toHours() + " hours before they start");
            }
        }
        booking.moveTo(target, now);
        return bookings.saveAndFlush(booking);
    }

    /** Someone else's booking is reported as missing to a customer, so ids cannot be probed. */
    private Booking visible(Actor actor, UUID id) {
        return bookings.findById(id)
                .filter(b -> actor.role().isStaff() || b.belongsTo(actor.userId()))
                .orElseThrow(() -> new NotFoundException("BOOKING_NOT_FOUND", "Booking " + id + " not found"));
    }

    private List<SlotCalculator.Window> windows(UUID resourceId, LocalDate date) {
        return workingHours.findByResourceIdAndDayOfWeekOrderByOpensAt(resourceId, (short) date.getDayOfWeek().getValue())
                .stream()
                .map(h -> new SlotCalculator.Window(h.getOpensAt(), h.getClosesAt()))
                .toList();
    }

    private Instant earliestStart() {
        return clock.instant().plus(properties.minimumNotice());
    }

    private static String sqlState(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
        }
        return null;
    }
}
