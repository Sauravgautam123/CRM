package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "campaign_targets")
public class CampaignTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long campaignId;
    private String msisdn;
    private String subscriberId;   // nullable - set when sourced from Subscriber Management
    private String source;         // SUBSCRIBER, MANUAL, IMPORTED
    private String deliveryStatus; // PENDING, SENT, DELIVERED, FAILED
    private String deliveredAt;
    private String errorMessage;

    public CampaignTarget() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }

    public String getMsisdn() { return msisdn; }
    public void setMsisdn(String msisdn) { this.msisdn = msisdn; }

    public String getSubscriberId() { return subscriberId; }
    public void setSubscriberId(String subscriberId) { this.subscriberId = subscriberId; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }

    public String getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(String deliveredAt) { this.deliveredAt = deliveredAt; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
