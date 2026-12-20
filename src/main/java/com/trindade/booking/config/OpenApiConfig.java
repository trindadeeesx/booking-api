package com.trindade.booking.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The JSON at /v3/api-docs is exported in CI and published as static docs on GitHub Pages. */
@Configuration
public class OpenApiConfig {

    private static final String DESCRIPTION = """
            Appointment booking for service businesses: a barbershop, a clinic, a restaurant.

            ## Guarantees

            - **No double booking.** A PostgreSQL exclusion constraint forbids two active bookings \
            whose time ranges overlap on the same resource. Two customers who press "book" at the \
            same instant: one gets `201`, the other `409 SLOT_TAKEN`. Back-to-back bookings are allowed.
            - **Honest availability.** Free start times come from the opening hours (several windows \
            per day), the service duration, the minimum notice and the bookings that still hold a slot, \
            computed in the business time zone.
            - **Explicit lifecycle.** `PENDING → CONFIRMED → COMPLETED / NO_SHOW`, or `CANCELLED`. \
            Invalid transitions are rejected; cancelling frees the slot.
            - **Roles.** CUSTOMER books and cancels their own bookings (until the cancellation notice), \
            STAFF runs the agenda, ADMIN manages the catalog and the team. Customers never see other \
            people's bookings.

            ## Authentication

            `POST /api/v1/auth/register` or `/login`, then `Authorization: Bearer <token>`. Browsing \
            resources, services and availability is public.

            ## Errors

            RFC 9457 Problem Details with a stable `code`.

            | Status | Codes |
            |---|---|
            | 400 | Validation errors |
            | 401 | Missing or invalid token, `INVALID_CREDENTIALS` |
            | 403 | `FORBIDDEN` (role not allowed) |
            | 404 | `RESOURCE_NOT_FOUND`, `SERVICE_NOT_FOUND`, `BOOKING_NOT_FOUND` |
            | 409 | `SLOT_TAKEN`, `CONCURRENT_UPDATE`, `EMAIL_IN_USE` |
            | 422 | `OUTSIDE_WORKING_HOURS`, `TOO_LATE_TO_BOOK`, `TOO_LATE_TO_CANCEL`, `INVALID_TRANSITION`, `TOO_EARLY` |
            """;

    @Bean
    OpenAPI bookingOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Booking API").version("v1").description(DESCRIPTION)
                        .license(new License().name("MIT")))
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
