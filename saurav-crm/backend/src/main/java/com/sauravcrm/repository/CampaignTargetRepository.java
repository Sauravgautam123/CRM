package com.sauravcrm.repository;

import com.sauravcrm.model.CampaignTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CampaignTargetRepository extends JpaRepository<CampaignTarget, Long> {
    List<CampaignTarget> findByCampaignId(Long campaignId);
    List<CampaignTarget> findByCampaignIdAndDeliveryStatus(Long campaignId, String deliveryStatus);
    long countByCampaignId(Long campaignId);
    void deleteByCampaignIdAndId(Long campaignId, Long id);
}
