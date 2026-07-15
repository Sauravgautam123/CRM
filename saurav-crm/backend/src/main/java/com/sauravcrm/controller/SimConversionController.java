package com.sauravcrm.controller;

import com.sauravcrm.model.SimConversionAuditLog;
import com.sauravcrm.model.SimConversionRequest;
import com.sauravcrm.model.Subscriber;
import com.sauravcrm.repository.SimConversionAuditLogRepository;
import com.sauravcrm.repository.SimConversionRequestRepository;
import com.sauravcrm.repository.SubscriberRepository;
import com.sauravcrm.service.AiService;
import com.sauravcrm.service.InvoiceSyncService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/sim-conversion")
public class SimConversionController {

    private static final Set<String> VALID_TYPES = Set.of(
        "PREPAID_TO_POSTPAID", "POSTPAID_TO_PREPAID", "SIM_SWAP", "PHYSICAL_TO_ESIM", "ESIM_TO_PHYSICAL");

    private final SimConversionRequestRepository repository;
    private final SimConversionAuditLogRepository auditLogRepository;
    private final SubscriberRepository subscriberRepository;
    private final AiService aiService;
    private final InvoiceSyncService invoiceSyncService;

    public SimConversionController(SimConversionRequestRepository repository,
                                    SimConversionAuditLogRepository auditLogRepository,
                                    SubscriberRepository subscriberRepository,
                                    AiService aiService,
                                    InvoiceSyncService invoiceSyncService) {
        this.repository = repository;
        this.auditLogRepository = auditLogRepository;
        this.subscriberRepository = subscriberRepository;
        this.aiService = aiService;
        this.invoiceSyncService = invoiceSyncService;
    }

    @GetMapping
    public List<SimConversionRequest> list(@RequestParam(required = false) String subscriberId) {
        if (subscriberId != null && !subscriberId.isBlank()) return repository.findBySubscriberId(subscriberId);
        return repository.findAll();
    }

    /** Check AI eligibility before submitting a request */
    @GetMapping("/eligibility")
    public Map<String, Object> eligibility(@RequestParam String subscriberId, @RequestParam String conversionType) {
        Subscriber s = subscriberRepository.findById(subscriberId).orElseThrow(() -> new NoSuchElementException("Subscriber not found"));
        return aiService.simConversionEligibility(s, conversionType);
    }

    @PostMapping
    public SimConversionRequest create(@RequestBody Map<String, Object> body) {
        String subscriberId = String.valueOf(body.get("subscriberId"));
        Subscriber s = subscriberRepository.findById(subscriberId).orElseThrow(() -> new NoSuchElementException("Subscriber not found"));
        String conversionType = String.valueOf(body.get("conversionType"));
        if (!VALID_TYPES.contains(conversionType)) {
            throw new IllegalArgumentException("Invalid conversion type: " + conversionType);
        }

        String simType = String.valueOf(body.getOrDefault("simType", ""));
        String iccid = String.valueOf(body.getOrDefault("iccid", ""));
        if ("PHYSICAL_TO_ESIM".equals(conversionType) || "ESIM_TO_PHYSICAL".equals(conversionType)) {
            String imsi = String.valueOf(body.getOrDefault("imsiNumber", ""));
            if (imsi.isBlank() || "null".equals(imsi)) {
                throw new IllegalArgumentException("IMSI Number is required for SIM type conversion.");
            }
        }

        Map<String, Object> eligibility = aiService.simConversionEligibility(s, conversionType);

        SimConversionRequest req = new SimConversionRequest();
        req.setSubscriberId(subscriberId);
        req.setConversionType(conversionType);
        req.setReason(String.valueOf(body.getOrDefault("reason", "")));
        req.setOldSimNumber(String.valueOf(body.getOrDefault("oldSimNumber", "")));
        req.setNewSimNumber(String.valueOf(body.getOrDefault("newSimNumber", "")));
        req.setImsiNumber(String.valueOf(body.getOrDefault("imsiNumber", "")));
        req.setKi(String.valueOf(body.getOrDefault("ki", "")));
        req.setOpcValue(String.valueOf(body.getOrDefault("opcValue", "")));
        req.setIccid(iccid);
        req.setMsisdn(String.valueOf(body.getOrDefault("msisdn", s.getMsisdn())));
        req.setSimType(simType.isBlank() ? "Physical" : simType);
        req.setSimStatus(String.valueOf(body.getOrDefault("simStatus", "Pending Activation")));
        req.setRequestedDate(LocalDate.now().toString());

        boolean isEligible = Boolean.TRUE.equals(eligibility.get("eligible"));
        req.setStatus(isEligible ? "Pending" : "Rejected");
        req.setAiEligibilityNote(String.join(" ", (List<String>) eligibility.get("notes")));

        SimConversionRequest saved = repository.save(req);
        log(saved.getId(), "CREATED", "Request created (" + conversionType + "), AI result: " + saved.getStatus());
        return saved;
    }

    @PutMapping("/{id}/status")
    public SimConversionRequest updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        SimConversionRequest req = repository.findById(id).orElseThrow(() -> new NoSuchElementException("Request not found"));
        String newStatus = body.get("status");
        String oldStatus = req.getStatus();
        req.setStatus(newStatus);
        req.setProcessedDate(LocalDate.now().toString());

        // On completion, actually apply the conversion to the subscriber record.
        if ("Completed".equalsIgnoreCase(newStatus)) {
            Subscriber s = subscriberRepository.findById(req.getSubscriberId()).orElse(null);
            if (s != null) {
                if ("PREPAID_TO_POSTPAID".equals(req.getConversionType())) s.setType("Postpaid");
                else if ("POSTPAID_TO_PREPAID".equals(req.getConversionType())) s.setType("Prepaid");
                Subscriber saved = subscriberRepository.save(s);
                // Item 6/7: the moment a conversion makes someone Postpaid, they
                // automatically appear in the Invoice module - no manual step needed.
                invoiceSyncService.ensureCurrentCycleInvoice(saved);
            }
            req.setSimStatus("Active");
        }

        SimConversionRequest saved = repository.save(req);
        log(saved.getId(), "STATUS_CHANGED", "Status changed from " + oldStatus + " to " + newStatus);
        return saved;
    }

    @GetMapping("/{id}/audit-log")
    public List<SimConversionAuditLog> auditLog(@PathVariable Long id) {
        return auditLogRepository.findByRequestIdOrderByIdDesc(id);
    }

    /** Full conversion history across all subscribers, for the History tab. */
    @GetMapping("/history")
    public List<SimConversionAuditLog> history() {
        return auditLogRepository.findAllByOrderByIdDesc();
    }

    private void log(Long requestId, String action, String details) {
        SimConversionAuditLog entry = new SimConversionAuditLog();
        entry.setRequestId(requestId);
        entry.setAction(action);
        entry.setDetails(details);
        entry.setPerformedBy("system"); // wire to authenticated user once auth is added
        entry.setTimestamp(LocalDateTime.now().toString());
        auditLogRepository.save(entry);
    }
}
