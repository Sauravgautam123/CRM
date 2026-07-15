package com.sauravcrm.repository;

import com.sauravcrm.model.SimConversionAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SimConversionAuditLogRepository extends JpaRepository<SimConversionAuditLog, Long> {
    List<SimConversionAuditLog> findByRequestIdOrderByIdDesc(Long requestId);
    List<SimConversionAuditLog> findAllByOrderByIdDesc();
}
