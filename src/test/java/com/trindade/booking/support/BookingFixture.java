package com.trindade.booking.support;

import com.trindade.booking.booking.Actor;
import com.trindade.booking.catalog.BookableService;
import com.trindade.booking.catalog.CatalogService;
import com.trindade.booking.catalog.Resource;
import com.trindade.booking.catalog.WorkingHours;
import com.trindade.booking.user.Role;
import com.trindade.booking.user.User;
import com.trindade.booking.user.UserService;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/** Builds a small shop: one professional working Mondays 09:00-12:00 and 13:00-18:00. */
@Component
public class BookingFixture {

    public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    /** Monday 7 January 2030, 08:00 in São Paulo. */
    public static final Instant MONDAY_8AM = at(8, 0);

    private final CatalogService catalog;
    private final UserService users;

    public BookingFixture(CatalogService catalog, UserService users) {
        this.catalog = catalog;
        this.users = users;
    }

    public static Instant at(int hour, int minute) {
        return LocalDateTime.of(2030, 1, 7, hour, minute).atZone(ZONE).toInstant();
    }

    public Resource professional() {
        Resource resource = catalog.createResource("Profissional " + UUID.randomUUID().toString().substring(0, 4));
        catalog.replaceWorkingHours(resource.getId(), List.of(
                WorkingHours.of(resource.getId(), DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                WorkingHours.of(resource.getId(), DayOfWeek.MONDAY, LocalTime.of(13, 0), LocalTime.of(18, 0))));
        return resource;
    }

    public BookableService haircut() {
        return catalog.createService("Corte", 30, 45_00);
    }

    public Actor customer() {
        return actor(Role.CUSTOMER);
    }

    public Actor staff() {
        return actor(Role.STAFF);
    }

    private Actor actor(Role role) {
        String id = UUID.randomUUID().toString();
        User user = users.create("Pessoa " + id.substring(0, 4), id + "@example.com", "password-123", role);
        return new Actor(user.getId(), role);
    }
}
