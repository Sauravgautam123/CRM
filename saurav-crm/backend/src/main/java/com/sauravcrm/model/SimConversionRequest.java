package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "sim_conversion_requests")
public class SimConversionRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String subscriberId;
    private String conversionType; // PREPAID_TO_POSTPAID, POSTPAID_TO_PREPAID, SIM_SWAP, PHYSICAL_TO_ESIM, ESIM_TO_PHYSICAL
    private String status;         // Pending, Approved, Rejected, Completed
    private String requestedDate;
    private String processedDate;
    private String reason;

    // --- SIM identifiers ---
    private String oldSimNumber;
    private String newSimNumber;
    private String imsiNumber;
    private String ki;
    private String opcValue;
    private String iccid;      // optional
    private String msisdn;
    private String simType;    // Physical, eSIM
    private String simStatus;  // Active, Inactive, Blocked, Pending Activation

    private String aiEligibilityNote;

    public SimConversionRequest() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSubscriberId() { return subscriberId; }
    public void setSubscriberId(String subscriberId) { this.subscriberId = subscriberId; }

    public String getConversionType() { return conversionType; }
    public void setConversionType(String conversionType) { this.conversionType = conversionType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRequestedDate() { return requestedDate; }
    public void setRequestedDate(String requestedDate) { this.requestedDate = requestedDate; }

    public String getProcessedDate() { return processedDate; }
    public void setProcessedDate(String processedDate) { this.processedDate = processedDate; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getOldSimNumber() { return oldSimNumber; }
    public void setOldSimNumber(String oldSimNumber) { this.oldSimNumber = oldSimNumber; }

    public String getNewSimNumber() { return newSimNumber; }
    public void setNewSimNumber(String newSimNumber) { this.newSimNumber = newSimNumber; }

    public String getImsiNumber() { return imsiNumber; }
    public void setImsiNumber(String imsiNumber) { this.imsiNumber = imsiNumber; }

    public String getKi() { return ki; }
    public void setKi(String ki) { this.ki = ki; }

    public String getOpcValue() { return opcValue; }
    public void setOpcValue(String opcValue) { this.opcValue = opcValue; }

    public String getIccid() { return iccid; }
    public void setIccid(String iccid) { this.iccid = iccid; }

    public String getMsisdn() { return msisdn; }
    public void setMsisdn(String msisdn) { this.msisdn = msisdn; }

    public String getSimType() { return simType; }
    public void setSimType(String simType) { this.simType = simType; }

    public String getSimStatus() { return simStatus; }
    public void setSimStatus(String simStatus) { this.simStatus = simStatus; }

    public String getAiEligibilityNote() { return aiEligibilityNote; }
    public void setAiEligibilityNote(String aiEligibilityNote) { this.aiEligibilityNote = aiEligibilityNote; }
}
