package com.trindade.booking.web;

import com.trindade.booking.booking.BookingService;
import com.trindade.booking.booking.BookingStatus;
import com.trindade.booking.security.CurrentActor;
import com.trindade.booking.web.Dtos.BookRequest;
import com.trindade.booking.web.Dtos.BookingResponse;
import com.trindade.booking.web.Dtos.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.util.UUID;

@Tag(name = "Bookings", description = "Booking lifecycle: PENDING → CONFIRMED → COMPLETED or NO_SHOW, or CANCELLED.")
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
class BookingController {

    private static final int MAX_PAGE_SIZE = 100;

    private final BookingService bookings;

    @Operation(summary = "Book a time slot",
            description = "Creates a PENDING booking for the caller. Returns 409 `SLOT_TAKEN` if another booking "
                    + "got the slot first, even when both requests arrive at the same moment.")
    @PostMapping
    ResponseEntity<BookingResponse> book(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid BookRequest request) {
        var booking = bookings.book(CurrentActor.of(jwt), request.resourceId(), request.serviceId(),
                request.startsAt(), request.note());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(booking.getId());
        return ResponseEntity.created(location).body(BookingResponse.of(booking));
    }

    @Operation(summary = "My bookings", description = "The caller's bookings, newest first.")
    @GetMapping("/mine")
    PageResponse<BookingResponse> mine(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(bookings.mine(CurrentActor.of(jwt), pageable(page, size)), BookingResponse::of);
    }

    @Operation(summary = "Agenda of a day", description = "STAFF and ADMIN. Optionally filtered by resource.")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    @GetMapping
    PageResponse<BookingResponse> agenda(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                         @RequestParam(required = false) UUID resourceId,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(bookings.agenda(date, resourceId, pageable(page, size)), BookingResponse::of);
    }

    @Operation(summary = "Get a booking", description = "Customers only see their own bookings.")
    @GetMapping("/{id}")
    BookingResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return BookingResponse.of(bookings.get(CurrentActor.of(jwt), id));
    }

    @Operation(summary = "Confirm a booking", description = "STAFF and ADMIN.")
    @PostMapping("/{id}/confirm")
    BookingResponse confirm(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return move(jwt, id, BookingStatus.CONFIRMED);
    }

    @Operation(summary = "Cancel a booking",
            description = "Customers can cancel their own bookings until the cancellation notice; staff at any time. "
                    + "The slot becomes free again.")
    @PostMapping("/{id}/cancel")
    BookingResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return move(jwt, id, BookingStatus.CANCELLED);
    }

    @Operation(summary = "Mark as completed", description = "STAFF and ADMIN, after the booking starts.")
    @PostMapping("/{id}/complete")
    BookingResponse complete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return move(jwt, id, BookingStatus.COMPLETED);
    }

    @Operation(summary = "Mark as no-show", description = "STAFF and ADMIN, after the booking starts.")
    @PostMapping("/{id}/no-show")
    BookingResponse noShow(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return move(jwt, id, BookingStatus.NO_SHOW);
    }

    private BookingResponse move(Jwt jwt, UUID id, BookingStatus target) {
        return BookingResponse.of(bookings.transition(CurrentActor.of(jwt), id, target));
    }

    private static PageRequest pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
    }
}
