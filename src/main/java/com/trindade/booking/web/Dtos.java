package com.trindade.booking.web;

import com.trindade.booking.booking.Booking;
import com.trindade.booking.booking.BookingStatus;
import com.trindade.booking.catalog.BookableService;
import com.trindade.booking.catalog.Resource;
import com.trindade.booking.catalog.WorkingHours;
import com.trindade.booking.user.Role;
import com.trindade.booking.user.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Request and response bodies. Kept apart from the entities so the API can evolve on its own. */
final class Dtos {

    private Dtos() {
    }

    record RegisterRequest(@NotBlank @Size(max = 120) String name, @NotBlank @Email @Size(max = 160) String email,
                           @NotBlank @Size(min = 8, max = 72) String password) {
    }

    record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    record TokenResponse(String token, Instant expiresAt) {
    }

    record CreateUserRequest(@NotBlank @Size(max = 120) String name, @NotBlank @Email @Size(max = 160) String email,
                             @NotBlank @Size(min = 8, max = 72) String password,
                             @NotNull @Schema(allowableValues = {"STAFF", "ADMIN"}) Role role) {
    }

    record UserResponse(UUID id, String name, String email, Role role) {
        static UserResponse of(User user) {
            return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
        }
    }

    record CreateResourceRequest(@NotBlank @Size(max = 120) @Schema(example = "Paulo") String name) {
    }

    record ResourceResponse(UUID id, String name) {
        static ResourceResponse of(Resource resource) {
            return new ResourceResponse(resource.getId(), resource.getName());
        }
    }

    record CreateServiceRequest(@NotBlank @Size(max = 120) @Schema(example = "Corte") String name,
                                @Min(5) @Max(480) @Schema(example = "30") int durationMinutes,
                                @NotNull @PositiveOrZero @Schema(example = "45.00") BigDecimal price) {
    }

    record ServiceResponse(UUID id, String name, int durationMinutes, BigDecimal price) {
        static ServiceResponse of(BookableService service) {
            return new ServiceResponse(service.getId(), service.getName(), service.getDurationMinutes(),
                    BigDecimal.valueOf(service.getPriceCents(), 2));
        }
    }

    record WorkingWindow(@NotNull DayOfWeek day, @NotNull @Schema(type = "string", example = "09:00") LocalTime opensAt,
                         @NotNull @Schema(type = "string", example = "18:00") LocalTime closesAt) {
        static WorkingWindow of(WorkingHours hours) {
            return new WorkingWindow(hours.day(), hours.getOpensAt(), hours.getClosesAt());
        }
    }

    record WorkingHoursRequest(@NotNull @Size(max = 50) List<@Valid WorkingWindow> windows) {
    }

    record AvailabilityResponse(UUID resourceId, UUID serviceId, String date, String timeZone, List<Instant> startTimes) {
    }

    record BookRequest(@NotNull UUID resourceId, @NotNull UUID serviceId,
                       @NotNull @Schema(example = "2030-01-07T13:00:00Z") Instant startsAt,
                       @Size(max = 500) String note) {
    }

    record BookingResponse(UUID id, UUID customerId, UUID resourceId, UUID serviceId, Instant startsAt, Instant endsAt,
                           BookingStatus status, String note, Instant createdAt) {
        static BookingResponse of(Booking b) {
            return new BookingResponse(b.getId(), b.getCustomerId(), b.getResourceId(), b.getServiceId(),
                    b.getStartsAt(), b.getEndsAt(), b.getStatus(), b.getNote(), b.getCreatedAt());
        }
    }

    record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        static <S, T> PageResponse<T> of(Page<S> page, Function<S, T> mapper) {
            return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                    page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }
}
