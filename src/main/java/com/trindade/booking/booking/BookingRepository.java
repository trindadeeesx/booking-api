package com.trindade.booking.booking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    /** Bookings that still hold their slot and overlap [from, to). */
    @Query("""
            select b from Booking b
            where b.resourceId = :resourceId
              and b.status in (com.trindade.booking.booking.BookingStatus.PENDING,
                               com.trindade.booking.booking.BookingStatus.CONFIRMED)
              and b.startsAt < :to and b.endsAt > :from
            order by b.startsAt
            """)
    List<Booking> findHoldingSlot(@Param("resourceId") UUID resourceId, @Param("from") Instant from,
                                  @Param("to") Instant to);

    Page<Booking> findByCustomerIdOrderByStartsAtDesc(UUID customerId, Pageable pageable);

    @Query("select b from Booking b where b.startsAt >= :from and b.startsAt < :to order by b.startsAt")
    Page<Booking> findAgenda(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("""
            select b from Booking b
            where b.resourceId = :resourceId and b.startsAt >= :from and b.startsAt < :to
            order by b.startsAt
            """)
    Page<Booking> findAgendaOfResource(@Param("resourceId") UUID resourceId, @Param("from") Instant from,
                                       @Param("to") Instant to, Pageable pageable);
}
