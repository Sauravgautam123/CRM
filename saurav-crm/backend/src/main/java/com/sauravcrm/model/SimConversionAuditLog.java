package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "sim_conversion_audit_logs")
public class SimConversionAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long requestId;
    private String action;     // CREATED, STATUS_CHANGED, ELIGIBILITY_CHECKED
    private String details;
    private String performedBy; // reserved for when auth/roles are wired in
    private String timestamp;

    public SimConversionAuditLog() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
}
