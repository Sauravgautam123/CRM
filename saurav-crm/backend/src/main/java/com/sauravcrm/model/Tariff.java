package com.sauravcrm.model;

import jakarta.persistence.*;

@Entity
@Table(name = "tariffs")
public class Tariff {

    @Id
    private String id; // e.g. TP-01

    private String name;
    private String category; // Prepaid, Postpaid, Broadband
    private Double price;
    private Integer validityDays;
    private Integer dataGb;
    private String voice;
    private Integer sms;
    private String status; // Active, Draft
    private Integer speedMbps; // broadband only

    public Tariff() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }

    public Integer getValidityDays() { return validityDays; }
    public void setValidityDays(Integer validityDays) { this.validityDays = validityDays; }

    public Integer getDataGb() { return dataGb; }
    public void setDataGb(Integer dataGb) { this.dataGb = dataGb; }

    public String getVoice() { return voice; }
    public void setVoice(String voice) { this.voice = voice; }

    public Integer getSms() { return sms; }
    public void setSms(Integer sms) { this.sms = sms; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getSpeedMbps() { return speedMbps; }
    public void setSpeedMbps(Integer speedMbps) { this.speedMbps = speedMbps; }
}
