package com.sauravcrm.controller;

import com.sauravcrm.model.Invoice;
import com.sauravcrm.model.Subscriber;
import com.sauravcrm.repository.InvoiceRepository;
import com.sauravcrm.repository.SubscriberRepository;
import com.sauravcrm.service.AiService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final SubscriberRepository subscriberRepository;
    private final InvoiceRepository invoiceRepository;
    private final AiService aiService;

    public AiController(SubscriberRepository subscriberRepository, InvoiceRepository invoiceRepository, AiService aiService) {
        this.subscriberRepository = subscriberRepository;
        this.invoiceRepository = invoiceRepository;
        this.aiService = aiService;
    }

    @PostMapping("/chatbot")
    public Map<String, Object> chatbot(@RequestBody Map<String, Object> body) {
        String message = String.valueOf(body.getOrDefault("message", ""));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reply", aiService.chatbotReply(message));
        return result;
    }

    /** Support page "check customer details properly" panel */
    @GetMapping("/customer-lookup")
    public Map<String, Object> customerLookup(@RequestParam String query) {
        List<Subscriber> matches = subscriberRepository
                .findByNameContainingIgnoreCaseOrMsisdnContainingOrIdContainingIgnoreCase(query, query, query);
        if (matches.isEmpty()) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("found", false);
            return result;
        }
        Subscriber s = matches.get(0);
        List<Invoice> invoices = invoiceRepository.findBySubscriberId(s.getId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("found", true);
        result.put("subscriber", s);
        result.put("ai360", aiService.customer360(s));
        result.put("recentInvoices", invoices);
        result.put("postpaidRuleWarnings", aiService.validatePostpaidRules(s));
        return result;
    }

    @GetMapping("/fraud-alerts")
    public List<Map<String, Object>> fraudAlerts() {
        return List.of(
                Map.of("severity", "high", "title", "Possible SIM cloning - MSISDN 98211xxxxx", "detail", "Simultaneous registration on two towers 340 km apart within 4 minutes."),
                Map.of("severity", "medium", "title", "Usage spike - Account AC-33210", "detail", "International call minutes up 640% vs 90-day average."),
                Map.of("severity", "medium", "title", "Device swap velocity", "detail", "Same IMEI seen across 5 SIMs in 24 hours.")
        );
    }

    @GetMapping("/usage-anomaly")
    public Map<String, Object> usageAnomaly() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", List.of("-6d", "-5d", "-4d", "-3d", "-2d", "-1d", "Today"));
        result.put("dataUsage", List.of(40, 42, 39, 45, 41, 44, 88));
        result.put("voiceUsage", List.of(30, 31, 29, 33, 30, 32, 34));
        return result;
    }

    @GetMapping("/risk-scoring")
    public List<Map<String, Object>> riskScoring() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Subscriber s : subscriberRepository.findAll()) result.add(aiService.riskScore(s));
        return result;
    }

    @GetMapping("/dunning-plan")
    public List<Map<String, Object>> dunningPlan() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Subscriber s : subscriberRepository.findAll()) {
            if (s.getOverdueCycles() > 0) result.add(aiService.dunningAction(s));
        }
        return result;
    }

    @GetMapping("/collection-prediction")
    public Map<String, Object> collectionPrediction() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", List.of("Wk1", "Wk2", "Wk3", "Wk4"));
        result.put("predictedCollectionPct", List.of(58, 71, 80, 89));
        return result;
    }

    @GetMapping("/churn-summary")
    public List<Map<String, Object>> churnSummary() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Subscriber s : subscriberRepository.findAll()) {
            Map<String, Object> c360 = aiService.customer360(s);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("subscriberId", s.getId());
            row.put("name", s.getName());
            int churnRisk = (Integer) c360.get("churnRisk");
            row.put("churnRisk", churnRisk);
            row.put("offer", churnRisk > 60 ? "Loyalty discount + free data add-on" : churnRisk > 30 ? "Plan review call, waive one fee" : "No action - healthy account");
            result.add(row);
        }
        result.sort((a, b) -> (Integer) b.get("churnRisk") - (Integer) a.get("churnRisk"));
        return result;
    }

    @GetMapping("/insights")
    public List<Map<String, Object>> insights() {
        return List.of(
                Map.of("icon", "\ud83d\udcc8", "title", "Collections up 6% week-over-week", "sub", "Driven by AI-timed dunning reminders on the postpaid base."),
                Map.of("icon", "\u26a0\ufe0f", "title", "Unusual spike in failed recharges, Circle West", "sub", "Correlated with a payment gateway outage window, 2:10-2:40 AM."),
                Map.of("icon", "\ud83e\udde0", "title", "212 accounts under-billed for add-ons", "sub", "Revenue leakage detection surfaced \u20b93.1L in missing charges."),
                Map.of("icon", "\ud83d\uded1", "title", "Possible SIM cloning on 3 MSISDNs", "sub", "Flagged for fraud review - auto-suspended pending verification.")
        );
    }

    @GetMapping("/notifications-plan")
    public List<Map<String, Object>> notificationsPlan() {
        return List.of(
                Map.of("segment", "Bill-due reminders", "channel", "WhatsApp", "window", "7:30-8:30 PM"),
                Map.of("segment", "Low balance alerts", "channel", "SMS", "window", "Instant"),
                Map.of("segment", "Retention offers", "channel", "App push", "window", "12:00-1:00 PM")
        );
    }

    @PostMapping("/report")
    public Map<String, Object> report(@RequestBody Map<String, Object> body) {
        String prompt = String.valueOf(body.getOrDefault("prompt", ""));
        String p = prompt.toLowerCase();
        Map<String, Object> result = new LinkedHashMap<>();

        if (p.contains("unpaid")) {
            List<Invoice> unpaid = invoiceRepository.findByStatusIgnoreCase("Unpaid");
            result.put("title", "Unpaid Invoices This Month");
            result.put("total", unpaid.size());
            result.put("totalAmount", unpaid.stream().mapToDouble(Invoice::getAmount).sum());
            result.put("rows", unpaid.stream().map(i -> Map.of("invoice", i.getId(), "subscriber", i.getSubscriberId(), "amount", i.getAmount())).toList());
        } else if (p.contains("churn")) {
            List<Subscriber> risky = subscriberRepository.findAll().stream()
                    .filter(s -> s.getOverdueCycles() > 0 || s.getTenureMonths() < 6).toList();
            result.put("title", "Top Churn-Risk Accounts");
            result.put("total", risky.size());
            result.put("rows", risky.stream().map(s -> Map.of("subscriber", s.getId(), "name", s.getName(), "overdueCycles", s.getOverdueCycles(), "tenureMonths", s.getTenureMonths())).toList());
        } else if (p.contains("leakage") || p.contains("revenue")) {
            result.put("title", "Revenue Leakage by Category");
            result.put("rows", List.of(
                    Map.of("category", "Unbilled add-ons", "accounts", 212, "impact", 310000),
                    Map.of("category", "Rate plan mismatch", "accounts", 64, "impact", 140000),
                    Map.of("category", "Expired promo still applied", "accounts", 39, "impact", 60000)
            ));
        } else {
            result.put("title", prompt);
            result.put("rows", List.of());
            result.put("note", "This report type is not wired to seed data yet - connect it to your data warehouse query for a live result.");
        }
        return result;
    }
}
