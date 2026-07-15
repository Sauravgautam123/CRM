package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "campaigns")
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private String targetSegment;   // e.g. "High churn risk", "Broadband upsell"
    private String offerDescription;
    private String smsTemplate;
    private String senderId;
    private String channel;         // SMS, WhatsApp, Push, Email
    private String status;          // Draft, Scheduled, Active, Completed
    private String startDate;
    private String endDate;
    private Integer targetCount = 0;
    private Double conversionRatePct = 0.0;

    // --- Scheduling ---
    private String scheduleType;      // IMMEDIATE, DATE, TIME, MULTIPLE_DAYS, WEEKLY, MONTHLY, BEFORE_TIME, AFTER_TIME, EXACT_TIME
    private String scheduleDate;      // yyyy-MM-dd, for DATE / EXACT_TIME
    private String scheduleTime;      // HH:mm, for TIME / BEFORE_TIME / AFTER_TIME / EXACT_TIME
    private Boolean repeatEnabled = false;
    private String repeatDays;        // comma-separated weekdays for MULTIPLE_DAYS / WEEKLY, e.g. "MON,WED,FRI"
    private Integer repeatDayOfMonth; // for MONTHLY

    // --- Delivery / progress ---
    private Double progressPct = 0.0;
    private Integer deliveredCount = 0;
    private Integer failedCount = 0;

    private String createdAt;

    public Campaign() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTargetSegment() { return targetSegment; }
    public void setTargetSegment(String targetSegment) { this.targetSegment = targetSegment; }

    public String getOfferDescription() { return offerDescription; }
    public void setOfferDescription(String offerDescription) { this.offerDescription = offerDescription; }

    public String getSmsTemplate() { return smsTemplate; }
    public void setSmsTemplate(String smsTemplate) { this.smsTemplate = smsTemplate; }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }

    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public Integer getTargetCount() { return targetCount; }
    public void setTargetCount(Integer targetCount) { this.targetCount = targetCount; }

    public Double getConversionRatePct() { return conversionRatePct; }
    public void setConversionRatePct(Double conversionRatePct) { this.conversionRatePct = conversionRatePct; }

    public String getScheduleType() { return scheduleType; }
    public void setScheduleType(String scheduleType) { this.scheduleType = scheduleType; }

    public String getScheduleDate() { return scheduleDate; }
    public void setScheduleDate(String scheduleDate) { this.scheduleDate = scheduleDate; }

    public String getScheduleTime() { return scheduleTime; }
    public void setScheduleTime(String scheduleTime) { this.scheduleTime = scheduleTime; }

    public Boolean getRepeatEnabled() { return repeatEnabled; }
    public void setRepeatEnabled(Boolean repeatEnabled) { this.repeatEnabled = repeatEnabled; }

    public String getRepeatDays() { return repeatDays; }
    public void setRepeatDays(String repeatDays) { this.repeatDays = repeatDays; }

    public Integer getRepeatDayOfMonth() { return repeatDayOfMonth; }
    public void setRepeatDayOfMonth(Integer repeatDayOfMonth) { this.repeatDayOfMonth = repeatDayOfMonth; }

    public Double getProgressPct() { return progressPct; }
    public void setProgressPct(Double progressPct) { this.progressPct = progressPct; }

    public Integer getDeliveredCount() { return deliveredCount; }
    public void setDeliveredCount(Integer deliveredCount) { this.deliveredCount = deliveredCount; }

    public Integer getFailedCount() { return failedCount; }
    public void setFailedCount(Integer failedCount) { this.failedCount = failedCount; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
