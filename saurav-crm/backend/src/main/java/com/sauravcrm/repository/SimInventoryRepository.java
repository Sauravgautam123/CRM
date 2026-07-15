package com.sauravcrm.repository;

import com.sauravcrm.model.SimInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SimInventoryRepository extends JpaRepository<SimInventory, String> {

    boolean existsByImsi(String imsi);
    boolean existsByIccid(String iccid);
    boolean existsByMsisdn(String msisdn);
    Optional<SimInventory> findByImsi(String imsi);

    @Query("""
        SELECT s FROM SimInventory s
        WHERE (:status IS NULL OR s.status = :status)
          AND (:simType IS NULL OR s.simType = :simType)
          AND (:q IS NULL OR LOWER(s.msisdn) LIKE %:q% OR LOWER(s.imsi) LIKE %:q%
               OR LOWER(s.iccid) LIKE %:q% OR LOWER(s.batchNumber) LIKE %:q% OR LOWER(s.vendor) LIKE %:q%)
        """)
    List<SimInventory> search(@Param("q") String q, @Param("status") String status, @Param("simType") String simType);
}
