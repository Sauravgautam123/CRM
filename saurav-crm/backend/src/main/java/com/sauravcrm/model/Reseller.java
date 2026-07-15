package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "resellers")
public class Reseller {

    @Id
    private String id; // e.g. RS-001

    private String resellerName;
    private String shopBusinessName;
    private String ownerName;
    private String mobileNumber;
    private String email;

    private String groupName; // item 4 - Credit Limit section

    private String address;
    private String city;
    private String state;
    private String country;
    private String pinCode;

    private String gstNumber;   // optional
    private String panNumber;   // optional

    // --- CBM: reseller wallet balance ---
    // Null (not 0.0) until an opening balance is actually set - item 3.
    private Double walletBalance;

    // --- Credit Limit section (item 4) ---
    private Double discountPct;   // null until configured - item 3
    private Double creditLimit;   // null until configured - item 3
    private Double totalAmount;
    private Double discountAmount;      // always derived: totalAmount * discountPct / 100
    private Double finalPayableAmount;  // always derived: totalAmount - discountAmount

    private String paymentTerms; // e.g. "Net 30", "Prepaid", "COD"
    private String status = "Active"; // Active, Inactive
    private String notes;

    // Kept for the existing Sales Report feature
    private Double monthlySales = 0.0;
    private Integer activations = 0;
    private Double commissionRate = 6.0;

    private String createdAt;
    private String updatedAt;

    public Reseller() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getResellerName() { return resellerName; }
    public void setResellerName(String resellerName) { this.resellerName = resellerName; }

    public String getShopBusinessName() { return shopBusinessName; }
    public void setShopBusinessName(String shopBusinessName) { this.shopBusinessName = shopBusinessName; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getPinCode() { return pinCode; }
    public void setPinCode(String pinCode) { this.pinCode = pinCode; }

    public String getGstNumber() { return gstNumber; }
    public void setGstNumber(String gstNumber) { this.gstNumber = gstNumber; }

    public String getPanNumber() { return panNumber; }
    public void setPanNumber(String panNumber) { this.panNumber = panNumber; }

    public Double getWalletBalance() { return walletBalance; }
    public void setWalletBalance(Double walletBalance) { this.walletBalance = walletBalance; }

    public Double getDiscountPct() { return discountPct; }
    public void setDiscountPct(Double discountPct) { this.discountPct = discountPct; }

    public Double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }

    public Double getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(Double discountAmount) { this.discountAmount = discountAmount; }

    public Double getFinalPayableAmount() { return finalPayableAmount; }
    public void setFinalPayableAmount(Double finalPayableAmount) { this.finalPayableAmount = finalPayableAmount; }

    public Double getCreditLimit() { return creditLimit; }
    public void setCreditLimit(Double creditLimit) { this.creditLimit = creditLimit; }

    public String getPaymentTerms() { return paymentTerms; }
    public void setPaymentTerms(String paymentTerms) { this.paymentTerms = paymentTerms; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Double getMonthlySales() { return monthlySales; }
    public void setMonthlySales(Double monthlySales) { this.monthlySales = monthlySales; }

    public Integer getActivations() { return activations; }
    public void setActivations(Integer activations) { this.activations = activations; }

    public Double getCommissionRate() { return commissionRate; }
    public void setCommissionRate(Double commissionRate) { this.commissionRate = commissionRate; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
