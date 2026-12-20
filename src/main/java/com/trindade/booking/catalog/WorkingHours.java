package com.trindade.booking.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

/** One opening window of a resource on a weekday, in the business time zone. */
@Entity
@Table(name = "working_hours")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkingHours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    @Column(name = "day_of_week", nullable = false)
    private short dayOfWeek;

    @Column(name = "opens_at", nullable = false)
    private LocalTime opensAt;

    @Column(name = "closes_at", nullable = false)
    private LocalTime closesAt;

    public static WorkingHours of(UUID resourceId, DayOfWeek day, LocalTime opensAt, LocalTime closesAt) {
        WorkingHours hours = new WorkingHours();
        hours.resourceId = resourceId;
        hours.dayOfWeek = (short) day.getValue();
        hours.opensAt = opensAt;
        hours.closesAt = closesAt;
        return hours;
    }

    public DayOfWeek day() {
        return DayOfWeek.of(dayOfWeek);
    }
}
