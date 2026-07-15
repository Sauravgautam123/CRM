package com.sauravcrm.repository;

import com.sauravcrm.model.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, String> {

    @Query("""
        SELECT c FROM Complaint c
        WHERE (:status IS NULL OR c.status = :status)
          AND (:priority IS NULL OR c.priority = :priority)
          AND (:complaintType IS NULL OR c.complaintType = :complaintType)
          AND (:q IS NULL OR LOWER(c.id) LIKE %:q% OR LOWER(c.msisdn) LIKE %:q%
               OR LOWER(c.description) LIKE %:q% OR LOWER(c.assignedEngineer) LIKE %:q%)
        ORDER BY c.createdDate DESC
        """)
    List<Complaint> search(@Param("q") String q, @Param("status") String status,
                            @Param("priority") String priority, @Param("complaintType") String complaintType);
}
