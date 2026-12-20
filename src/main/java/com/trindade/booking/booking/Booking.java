package com.trindade.booking.booking;

import com.trindade.booking.shared.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bookings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "resource_id", nullable = false, updatable = false)
    private UUID resourceId;

    @Column(name = "service_id", nullable = false, updatable = false)
    private UUID serviceId;

    @Column(name = "starts_at", nullable = false, updatable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false, updatable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Two staff members changing the same booking at once: the second gets a conflict. */
    @Version
    private long version;

    static Booking request(UUID customerId, UUID resourceId, UUID serviceId, Instant startsAt, Instant endsAt,
                           String note, Instant now) {
        Booking booking = new Booking();
        booking.id = UUID.randomUUID();
        booking.customerId = customerId;
        booking.resourceId = resourceId;
        booking.serviceId = serviceId;
        booking.startsAt = startsAt;
        booking.endsAt = endsAt;
        booking.status = BookingStatus.PENDING;
        booking.note = note;
        booking.createdAt = now;
        booking.updatedAt = now;
        return booking;
    }

    void moveTo(BookingStatus target, Instant now) {
        if (!status.canMoveTo(target)) {
            throw new BusinessRuleException("INVALID_TRANSITION",
                    "A " + status + " booking cannot become " + target);
        }
        if ((target == BookingStatus.COMPLETED || target == BookingStatus.NO_SHOW) && now.isBefore(startsAt)) {
            throw new BusinessRuleException("TOO_EARLY", "A booking can only be " + target + " after it starts");
        }
        status = target;
        updatedAt = now;
    }

    public boolean belongsTo(UUID userId) {
        return customerId.equals(userId);
    }
}
