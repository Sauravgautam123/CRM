package com.sauravcrm.repository;

import com.sauravcrm.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, String> {
    List<Invoice> findByStatusIgnoreCase(String status);
    List<Invoice> findBySubscriberId(String subscriberId);
    List<Invoice> findByResellerId(String resellerId);
}
