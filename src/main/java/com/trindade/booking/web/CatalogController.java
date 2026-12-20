package com.trindade.booking.web;

import com.trindade.booking.booking.BookingService;
import com.trindade.booking.catalog.CatalogService;
import com.trindade.booking.catalog.WorkingHours;
import com.trindade.booking.config.BookingProperties;
import com.trindade.booking.web.Dtos.AvailabilityResponse;
import com.trindade.booking.web.Dtos.CreateResourceRequest;
import com.trindade.booking.web.Dtos.CreateServiceRequest;
import com.trindade.booking.web.Dtos.ResourceResponse;
import com.trindade.booking.web.Dtos.ServiceResponse;
import com.trindade.booking.web.Dtos.WorkingHoursRequest;
import com.trindade.booking.web.Dtos.WorkingWindow;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Tag(name = "Catalog", description = "Resources (who or what is booked), services, opening hours and free time slots.")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class CatalogController {

    private final CatalogService catalog;
    private final BookingService bookings;
    private final BookingProperties properties;

    @Operation(summary = "List resources")
    @SecurityRequirements
    @GetMapping("/resources")
    List<ResourceResponse> resources() {
        return catalog.activeResources().stream().map(ResourceResponse::of).toList();
    }

    @Operation(summary = "Add a resource", description = "ADMIN only.")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/resources")
    @ResponseStatus(HttpStatus.CREATED)
    ResourceResponse createResource(@RequestBody @Valid CreateResourceRequest request) {
        return ResourceResponse.of(catalog.createResource(request.name()));
    }

    @Operation(summary = "Weekly opening hours of a resource")
    @SecurityRequirements
    @GetMapping("/resources/{id}/working-hours")
    List<WorkingWindow> workingHours(@PathVariable UUID id) {
        return catalog.workingHours(id).stream().map(WorkingWindow::of).toList();
    }

    @Operation(summary = "Replace the opening hours of a resource",
            description = "ADMIN only. Times are in the business time zone; a day may have several windows.")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/resources/{id}/working-hours")
    List<WorkingWindow> replaceWorkingHours(@PathVariable UUID id, @RequestBody @Valid WorkingHoursRequest request) {
        List<WorkingHours> windows = request.windows().stream()
                .map(w -> WorkingHours.of(id, w.day(), w.opensAt(), w.closesAt()))
                .toList();
        return catalog.replaceWorkingHours(id, windows).stream().map(WorkingWindow::of).toList();
    }

    @Operation(summary = "Free start times",
            description = "Start times on `date` (business time zone) where the service fits in the opening hours "
                    + "without overlapping another booking, respecting the minimum notice.")
    @SecurityRequirements
    @GetMapping("/resources/{id}/availability")
    AvailabilityResponse availability(@PathVariable UUID id, @RequestParam UUID serviceId,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return new AvailabilityResponse(id, serviceId, date.toString(), properties.zone().getId(),
                bookings.availability(id, serviceId, date));
    }

    @Operation(summary = "List services")
    @SecurityRequirements
    @GetMapping("/services")
    List<ServiceResponse> services() {
        return catalog.activeServices().stream().map(ServiceResponse::of).toList();
    }

    @Operation(summary = "Add a service", description = "ADMIN only.")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    ServiceResponse createService(@RequestBody @Valid CreateServiceRequest request) {
        long cents = request.price().setScale(2, java.math.RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
        return ServiceResponse.of(catalog.createService(request.name(), request.durationMinutes(), cents));
    }
}
