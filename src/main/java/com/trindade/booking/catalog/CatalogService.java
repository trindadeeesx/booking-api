package com.trindade.booking.catalog;

import com.trindade.booking.shared.BusinessRuleException;
import com.trindade.booking.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CatalogService {

    private final ResourceRepository resources;
    private final BookableServiceRepository services;
    private final WorkingHoursRepository workingHours;
    private final Clock clock;

    @Transactional
    public Resource createResource(String name) {
        return resources.save(Resource.create(name.strip(), clock.instant()));
    }

    @Transactional
    public BookableService createService(String name, int durationMinutes, long priceCents) {
        return services.save(BookableService.create(name.strip(), durationMinutes, priceCents, clock.instant()));
    }

    @Transactional(readOnly = true)
    public List<Resource> activeResources() {
        return resources.findByActiveTrueOrderByName();
    }

    @Transactional(readOnly = true)
    public List<BookableService> activeServices() {
        return services.findByActiveTrueOrderByName();
    }

    @Transactional(readOnly = true)
    public Resource resource(UUID id) {
        return resources.findById(id).filter(Resource::isActive)
                .orElseThrow(() -> new NotFoundException("RESOURCE_NOT_FOUND", "Resource " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public BookableService service(UUID id) {
        return services.findById(id).filter(BookableService::isActive)
                .orElseThrow(() -> new NotFoundException("SERVICE_NOT_FOUND", "Service " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<WorkingHours> workingHours(UUID resourceId) {
        resource(resourceId);
        return workingHours.findByResourceIdOrderByDayOfWeekAscOpensAtAsc(resourceId);
    }

    /** Replaces the whole weekly schedule. Windows of the same day may not overlap. */
    @Transactional
    public List<WorkingHours> replaceWorkingHours(UUID resourceId, List<WorkingHours> windows) {
        resource(resourceId);
        Map<DayOfWeek, List<WorkingHours>> byDay = windows.stream()
                .collect(Collectors.groupingBy(WorkingHours::day));
        for (List<WorkingHours> day : byDay.values()) {
            List<WorkingHours> sorted = day.stream().sorted(Comparator.comparing(WorkingHours::getOpensAt)).toList();
            for (int i = 0; i < sorted.size(); i++) {
                WorkingHours current = sorted.get(i);
                if (!current.getClosesAt().isAfter(current.getOpensAt())) {
                    throw new BusinessRuleException("INVALID_WORKING_HOURS", "A window must close after it opens");
                }
                if (i > 0 && sorted.get(i - 1).getClosesAt().isAfter(current.getOpensAt())) {
                    throw new BusinessRuleException("INVALID_WORKING_HOURS",
                            "Windows on " + current.day() + " overlap");
                }
            }
        }
        workingHours.deleteByResourceId(resourceId);
        workingHours.flush();
        return workingHours.saveAll(windows);
    }
}
