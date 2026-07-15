package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "campaign_logs")
public class CampaignLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long campaignId;
    private String timestamp;
    private String event;   // CREATED, SCHEDULED, LAUNCHED, DELIVERY_UPDATE, RETRY, COMPLETED
    private String details;

    public CampaignLog() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
}
