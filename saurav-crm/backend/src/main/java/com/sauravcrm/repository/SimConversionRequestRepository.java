package com.sauravcrm.repository;

import com.sauravcrm.model.SimConversionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SimConversionRequestRepository extends JpaRepository<SimConversionRequest, Long> {
    List<SimConversionRequest> findBySubscriberId(String subscriberId);
}
