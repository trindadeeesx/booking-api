package com.trindade.booking.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BookableServiceRepository extends JpaRepository<BookableService, UUID> {

    List<BookableService> findByActiveTrueOrderByName();
}
