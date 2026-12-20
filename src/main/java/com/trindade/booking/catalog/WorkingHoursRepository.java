package com.trindade.booking.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {

    List<WorkingHours> findByResourceIdOrderByDayOfWeekAscOpensAtAsc(UUID resourceId);

    List<WorkingHours> findByResourceIdAndDayOfWeekOrderByOpensAt(UUID resourceId, short dayOfWeek);

    @Modifying
    @Query("delete from WorkingHours h where h.resourceId = :resourceId")
    void deleteByResourceId(@Param("resourceId") UUID resourceId);
}
