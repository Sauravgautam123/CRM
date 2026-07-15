package com.sauravcrm.repository;

import com.sauravcrm.model.Tariff;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TariffRepository extends JpaRepository<Tariff, String> {
    List<Tariff> findByCategoryIgnoreCase(String category);
    List<Tariff> findByStatus(String status);
    Optional<Tariff> findByNameIgnoreCase(String name);
}
