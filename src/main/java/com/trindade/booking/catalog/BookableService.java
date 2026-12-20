package com.trindade.booking.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Something a customer books, with a fixed duration (a haircut, a cleaning). */
@Entity
@Table(name = "services")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookableService {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static BookableService create(String name, int durationMinutes, long priceCents, Instant now) {
        BookableService service = new BookableService();
        service.id = UUID.randomUUID();
        service.name = name;
        service.durationMinutes = durationMinutes;
        service.priceCents = priceCents;
        service.active = true;
        service.createdAt = now;
        return service;
    }

    public Duration duration() {
        return Duration.ofMinutes(durationMinutes);
    }
}
