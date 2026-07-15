package com.sauravcrm.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "sim_inventory")
public class SimInventory {

    @Id
    private String id; // e.g. INV-0001

    private String msisdn;
    private String imsi;
    private String ki;
    private String opc;
    private String iccid;
    private String simType;   // Physical SIM, Micro SIM, Nano SIM, eSIM
    private String status = "Available"; // Available, Assigned, Reserved, Blocked
    private String batchNumber;
    private String vendor;
    private LocalDate purchaseDate;
    private String assignedSubscriberId; // nullable - set when Assigned

    private String createdDate;
    private String updatedDate;
    private String createdBy;
    private String updatedBy;

    public SimInventory() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMsisdn() { return msisdn; }
    public void setMsisdn(String msisdn) { this.msisdn = msisdn; }

    public String getImsi() { return imsi; }
    public void setImsi(String imsi) { this.imsi = imsi; }

    public String getKi() { return ki; }
    public void setKi(String ki) { this.ki = ki; }

    public String getOpc() { return opc; }
    public void setOpc(String opc) { this.opc = opc; }

    public String getIccid() { return iccid; }
    public void setIccid(String iccid) { this.iccid = iccid; }

    public String getSimType() { return simType; }
    public void setSimType(String simType) { this.simType = simType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }

    public String getVendor() { return vendor; }
    public void setVendor(String vendor) { this.vendor = vendor; }

    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }

    public String getAssignedSubscriberId() { return assignedSubscriberId; }
    public void setAssignedSubscriberId(String assignedSubscriberId) { this.assignedSubscriberId = assignedSubscriberId; }

    public String getCreatedDate() { return createdDate; }
    public void setCreatedDate(String createdDate) { this.createdDate = createdDate; }

    public String getUpdatedDate() { return updatedDate; }
    public void setUpdatedDate(String updatedDate) { this.updatedDate = updatedDate; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}
