package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "subscribers")
public class Subscriber {

    @Id
    private String id; // e.g. SUB-1001

    private String name;
    private String msisdn;
    private String plan;
    private String type;   // PREPAID, POSTPAID, BROADBAND
    private String status; // ACTIVE, SUSPENDED

    private Integer tenureMonths = 0;
    private Double avgMonthlyUsageGb = 0.0;
    private Integer overdueCycles = 0;

    private String address;

    // --- CBM: prepaid balance ---
    private Double balance = 0.0;

    // --- Postpaid-only fields ---
    private String email;
    private String alternateNumber;
    private String organizationId;
    private Double creditLimit = 0.0;
    private Integer billingCycleDay = 1;

    public Subscriber() {}

    // --- getters / setters ---
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getMsisdn() { return msisdn; }
    public void setMsisdn(String msisdn) { this.msisdn = msisdn; }

    public String getPlan() { return plan; }
    public void setPlan(String plan) { this.plan = plan; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getTenureMonths() { return tenureMonths; }
    public void setTenureMonths(Integer tenureMonths) { this.tenureMonths = tenureMonths; }

    public Double getAvgMonthlyUsageGb() { return avgMonthlyUsageGb; }
    public void setAvgMonthlyUsageGb(Double avgMonthlyUsageGb) { this.avgMonthlyUsageGb = avgMonthlyUsageGb; }

    public Integer getOverdueCycles() { return overdueCycles; }
    public void setOverdueCycles(Integer overdueCycles) { this.overdueCycles = overdueCycles; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Double getBalance() { return balance; }
    public void setBalance(Double balance) { this.balance = balance; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAlternateNumber() { return alternateNumber; }
    public void setAlternateNumber(String alternateNumber) { this.alternateNumber = alternateNumber; }

    public String getOrganizationId() { return organizationId; }
    public void setOrganizationId(String organizationId) { this.organizationId = organizationId; }

    public Double getCreditLimit() { return creditLimit; }
    public void setCreditLimit(Double creditLimit) { this.creditLimit = creditLimit; }

    public Integer getBillingCycleDay() { return billingCycleDay; }
    public void setBillingCycleDay(Integer billingCycleDay) { this.billingCycleDay = billingCycleDay; }
}
