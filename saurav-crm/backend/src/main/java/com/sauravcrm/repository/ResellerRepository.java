package com.sauravcrm.repository;

import com.sauravcrm.model.Reseller;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResellerRepository extends JpaRepository<Reseller, String> {

    Page<Reseller> findByResellerNameContainingIgnoreCaseOrShopBusinessNameContainingIgnoreCaseOrMobileNumberContainingOrIdContainingIgnoreCase(
        String resellerName, String shopBusinessName, String mobileNumber, String id, Pageable pageable);

    List<Reseller> findByStatus(String status);
}
