package com.sauravcrm.controller;

import com.sauravcrm.model.*;
import com.sauravcrm.repository.*;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/campaigns")
public class CampaignController {

    private static final Set<String> VALID_SCHEDULE_TYPES = Set.of(
        "IMMEDIATE", "DATE", "TIME", "MULTIPLE_DAYS", "WEEKLY", "MONTHLY",
        "BEFORE_TIME", "AFTER_TIME", "EXACT_TIME");

    private final CampaignRepository campaignRepository;
    private final CampaignTargetRepository targetRepository;
    private final CampaignLogRepository logRepository;
    private final SubscriberRepository subscriberRepository;

    public CampaignController(CampaignRepository campaignRepository, CampaignTargetRepository targetRepository,
                               CampaignLogRepository logRepository, SubscriberRepository subscriberRepository) {
        this.campaignRepository = campaignRepository;
        this.targetRepository = targetRepository;
        this.logRepository = logRepository;
        this.subscriberRepository = subscriberRepository;
    }

    @GetMapping
    public List<Campaign> list() {
        return campaignRepository.findAll();
    }

    @GetMapping("/{id}")
    public Campaign get(@PathVariable Long id) {
        return campaignRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Campaign not found"));
    }

    @PostMapping
    public Campaign create(@RequestBody Campaign input) {
        if (input.getName() == null || input.getName().isBlank()) throw new IllegalArgumentException("Campaign Name is required.");
        if (input.getScheduleType() != null && !VALID_SCHEDULE_TYPES.contains(input.getScheduleType())) {
            throw new IllegalArgumentException("Invalid schedule type: " + input.getScheduleType());
        }
        if (input.getStatus() == null || input.getStatus().isBlank()) {
            input.setStatus("IMMEDIATE".equals(input.getScheduleType()) || input.getScheduleType() == null ? "Draft" : "Scheduled");
        }
        if (input.getScheduleType() == null) input.setScheduleType("IMMEDIATE");
        input.setCreatedAt(LocalDateTime.now().toString());
        Campaign saved = campaignRepository.save(input);
        log(saved.getId(), "CREATED", "Campaign created with schedule type " + saved.getScheduleType());
        return saved;
    }

    @PutMapping("/{id}")
    public Campaign update(@PathVariable Long id, @RequestBody Map<String, Object> updates) {
        Campaign c = campaignRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        String oldStatus = c.getStatus();
        if (updates.containsKey("name")) c.setName(String.valueOf(updates.get("name")));
        if (updates.containsKey("description")) c.setDescription(String.valueOf(updates.get("description")));
        if (updates.containsKey("targetSegment")) c.setTargetSegment(String.valueOf(updates.get("targetSegment")));
        if (updates.containsKey("offerDescription")) c.setOfferDescription(String.valueOf(updates.get("offerDescription")));
        if (updates.containsKey("smsTemplate")) c.setSmsTemplate(String.valueOf(updates.get("smsTemplate")));
        if (updates.containsKey("senderId")) c.setSenderId(String.valueOf(updates.get("senderId")));
        if (updates.containsKey("channel")) c.setChannel(String.valueOf(updates.get("channel")));
        if (updates.containsKey("status")) c.setStatus(String.valueOf(updates.get("status")));
        if (updates.containsKey("scheduleType")) c.setScheduleType(String.valueOf(updates.get("scheduleType")));
        if (updates.containsKey("scheduleDate")) c.setScheduleDate(String.valueOf(updates.get("scheduleDate")));
        if (updates.containsKey("scheduleTime")) c.setScheduleTime(String.valueOf(updates.get("scheduleTime")));
        if (updates.containsKey("repeatEnabled")) c.setRepeatEnabled(Boolean.valueOf(String.valueOf(updates.get("repeatEnabled"))));
        if (updates.containsKey("repeatDays")) c.setRepeatDays(String.valueOf(updates.get("repeatDays")));
        if (updates.containsKey("startDate")) c.setStartDate(String.valueOf(updates.get("startDate")));
        if (updates.containsKey("endDate")) c.setEndDate(String.valueOf(updates.get("endDate")));
        Campaign saved = campaignRepository.save(c);
        if (!Objects.equals(oldStatus, saved.getStatus())) log(saved.getId(), "STATUS_CHANGED", oldStatus + " -> " + saved.getStatus());
        return saved;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        campaignRepository.deleteById(id);
    }

    // --- MSISDN Management ---

    @GetMapping("/{id}/targets")
    public List<CampaignTarget> targets(@PathVariable Long id, @RequestParam(required = false) String search) {
        List<CampaignTarget> all = targetRepository.findByCampaignId(id);
        if (search == null || search.isBlank()) return all;
        String q = search.toLowerCase();
        return all.stream().filter(t -> t.getMsisdn().toLowerCase().contains(q)
                || (t.getSubscriberId() != null && t.getSubscriberId().toLowerCase().contains(q))).toList();
    }

    /** Manual entry or single Add MSISDN */
    @PostMapping("/{id}/targets")
    public CampaignTarget addTarget(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Campaign c = campaignRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        String msisdn = body.get("msisdn");
        if (msisdn == null || !msisdn.matches("\\d{10}")) throw new IllegalArgumentException("MSISDN must be exactly 10 digits.");
        CampaignTarget t = new CampaignTarget();
        t.setCampaignId(id);
        t.setMsisdn(msisdn);
        t.setSubscriberId(body.get("subscriberId"));
        t.setSource(body.getOrDefault("source", "MANUAL"));
        t.setDeliveryStatus("PENDING");
        CampaignTarget saved = targetRepository.save(t);
        refreshTargetCount(c);
        return saved;
    }

    /** Bulk selection from Subscriber Management */
    @PostMapping("/{id}/targets/from-subscribers")
    public Map<String, Object> addFromSubscribers(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Campaign c = campaignRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        @SuppressWarnings("unchecked")
        List<String> subscriberIds = (List<String>) body.get("subscriberIds");
        int added = 0;
        for (String sid : subscriberIds) {
            Subscriber s = subscriberRepository.findById(sid).orElse(null);
            if (s == null) continue;
            CampaignTarget t = new CampaignTarget();
            t.setCampaignId(id);
            t.setMsisdn(s.getMsisdn());
            t.setSubscriberId(s.getId());
            t.setSource("SUBSCRIBER");
            t.setDeliveryStatus("PENDING");
            targetRepository.save(t);
            added++;
        }
        refreshTargetCount(c);
        log(id, "TARGETS_ADDED", added + " subscriber(s) added from Subscriber Management.");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("added", added);
        return res;
    }

    /** Import MSISDNs (comma/newline separated paste, simulating a CSV import) */
    @PostMapping("/{id}/targets/import")
    public Map<String, Object> importTargets(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Campaign c = campaignRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        String raw = body.getOrDefault("msisdns", "");
        String[] parts = raw.split("[,\\n\\r\\s]+");
        int added = 0, skipped = 0;
        for (String part : parts) {
            if (part.isBlank()) continue;
            if (!part.matches("\\d{10}")) { skipped++; continue; }
            CampaignTarget t = new CampaignTarget();
            t.setCampaignId(id);
            t.setMsisdn(part);
            t.setSource("IMPORTED");
            t.setDeliveryStatus("PENDING");
            targetRepository.save(t);
            added++;
        }
        refreshTargetCount(c);
        log(id, "TARGETS_IMPORTED", added + " imported, " + skipped + " skipped (invalid format).");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("added", added);
        res.put("skipped", skipped);
        return res;
    }

    @DeleteMapping("/{id}/targets/{targetId}")
    public void removeTarget(@PathVariable Long id, @PathVariable Long targetId) {
        targetRepository.deleteByCampaignIdAndId(id, targetId);
        campaignRepository.findById(id).ifPresent(this::refreshTargetCount);
    }

    // --- Launch / delivery / retry / logs ---

    @PostMapping("/{id}/launch")
    public Campaign launch(@PathVariable Long id) {
        Campaign c = campaignRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        List<CampaignTarget> targets = targetRepository.findByCampaignId(id);
        if (targets.isEmpty()) throw new IllegalArgumentException("Cannot launch a campaign with no MSISDN targets.");

        c.setStatus("Active");
        int delivered = 0, failed = 0;
        for (CampaignTarget t : targets) {
            // Deterministic simulated delivery: ~90% delivered, ~10% failed, based on msisdn hash
            boolean ok = Math.floorMod(t.getMsisdn().hashCode(), 10) != 0;
            t.setDeliveryStatus(ok ? "DELIVERED" : "FAILED");
            t.setDeliveredAt(LocalDateTime.now().toString());
            if (!ok) t.setErrorMessage("Handset unreachable / network timeout");
            targetRepository.save(t);
            if (ok) delivered++; else failed++;
        }
        c.setDeliveredCount(delivered);
        c.setFailedCount(failed);
        c.setProgressPct(100.0);
        Campaign saved = campaignRepository.save(c);
        log(id, "LAUNCHED", "Sent to " + targets.size() + " target(s): " + delivered + " delivered, " + failed + " failed.");
        return saved;
    }

    @GetMapping("/{id}/delivery-report")
    public Map<String, Object> deliveryReport(@PathVariable Long id) {
        List<CampaignTarget> targets = targetRepository.findByCampaignId(id);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("total", targets.size());
        report.put("pending", targets.stream().filter(t -> "PENDING".equals(t.getDeliveryStatus())).count());
        report.put("delivered", targets.stream().filter(t -> "DELIVERED".equals(t.getDeliveryStatus())).count());
        report.put("failed", targets.stream().filter(t -> "FAILED".equals(t.getDeliveryStatus())).count());
        report.put("targets", targets);
        return report;
    }

    @PostMapping("/{id}/retry-failed")
    public Map<String, Object> retryFailed(@PathVariable Long id) {
        Campaign c = campaignRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        List<CampaignTarget> failedTargets = targetRepository.findByCampaignIdAndDeliveryStatus(id, "FAILED");
        int recovered = 0;
        for (CampaignTarget t : failedTargets) {
            boolean ok = Math.floorMod((t.getMsisdn() + "retry").hashCode(), 5) != 0; // ~80% recover on retry
            t.setDeliveryStatus(ok ? "DELIVERED" : "FAILED");
            t.setDeliveredAt(LocalDateTime.now().toString());
            t.setErrorMessage(ok ? null : "Retry failed - handset still unreachable");
            targetRepository.save(t);
            if (ok) recovered++;
        }
        c.setDeliveredCount(c.getDeliveredCount() + recovered);
        c.setFailedCount(c.getFailedCount() - recovered);
        campaignRepository.save(c);
        log(id, "RETRY", "Retried " + failedTargets.size() + " failed message(s), " + recovered + " recovered.");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("retried", failedTargets.size());
        res.put("recovered", recovered);
        return res;
    }

    @GetMapping("/{id}/logs")
    public List<CampaignLog> logs(@PathVariable Long id) {
        return logRepository.findByCampaignIdOrderByIdDesc(id);
    }

    private void refreshTargetCount(Campaign c) {
        c.setTargetCount((int) targetRepository.countByCampaignId(c.getId()));
        campaignRepository.save(c);
    }

    private void log(Long campaignId, String event, String details) {
        CampaignLog entry = new CampaignLog();
        entry.setCampaignId(campaignId);
        entry.setEvent(event);
        entry.setDetails(details);
        entry.setTimestamp(LocalDateTime.now().toString());
        logRepository.save(entry);
    }
}
