package com.sauravcrm.controller;

import com.sauravcrm.model.Invoice;
import com.sauravcrm.model.InvoiceLineItem;
import com.sauravcrm.model.Subscriber;
import com.sauravcrm.repository.InvoiceRepository;
import com.sauravcrm.repository.SubscriberRepository;
import com.sauravcrm.service.AiService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/billing")
public class BillingController {

    private final InvoiceRepository invoiceRepository;
    private final SubscriberRepository subscriberRepository;
    private final AiService aiService;

    public BillingController(InvoiceRepository invoiceRepository, SubscriberRepository subscriberRepository, AiService aiService) {
        this.invoiceRepository = invoiceRepository;
        this.subscriberRepository = subscriberRepository;
        this.aiService = aiService;
    }

    @GetMapping("/invoices")
    public List<Invoice> invoices(@RequestParam(required = false) String status) {
        if (status != null && !status.isBlank()) return invoiceRepository.findByStatusIgnoreCase(status);
        return invoiceRepository.findAll();
    }

    @GetMapping("/invoices/{id}/ai-summary")
    public Map<String, Object> aiSummary(@PathVariable String id) {
        Invoice invoice = invoiceRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Invoice not found"));
        Subscriber sub = subscriberRepository.findById(invoice.getSubscriberId()).orElse(null);
        String name = sub != null ? sub.getName() : invoice.getSubscriberId();

        List<Map<String, Object>> lineItems = new ArrayList<>();
        for (InvoiceLineItem li : invoice.getLineItems()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("label", li.getLabel());
            m.put("amount", li.getAmount());
            lineItems.add(m);
        }
        Map<String, Object> result = aiService.billSummary(name, invoice.getAmount(), lineItems);
        result.put("invoiceId", invoice.getId());
        return result;
    }

    @GetMapping("/failure-prediction")
    public List<Map<String, Object>> failurePrediction() {
        List<Map<String, Object>> predictions = new ArrayList<>();
        for (Subscriber s : subscriberRepository.findAll()) {
            String risk = "Low", reason = "No issues detected";
            if (s.getOverdueCycles() >= 2) { risk = "High"; reason = "Multiple overdue cycles on record"; }
            else if (s.getOverdueCycles() == 1) { risk = "Medium"; reason = "One overdue cycle, monitor closely"; }
            else if ("Suspended".equalsIgnoreCase(s.getStatus())) { risk = "High"; reason = "Account currently suspended"; }
            if (!risk.equals("Low")) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("subscriberId", s.getId());
                m.put("name", s.getName());
                m.put("risk", risk);
                m.put("reason", reason);
                predictions.add(m);
            }
        }
        return predictions;
    }

    @GetMapping("/anomalies")
    public Map<String, Object> anomalies() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", List.of("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"));
        result.put("failedRuns", List.of(4, 3, 18, 6, 5, 2, 3));
        result.put("expected", List.of(3, 3, 4, 4, 3, 2, 3));
        result.put("rootCause", "Spike on Wed traced to payment gateway timeout cluster (PG-02), 02:10-02:40.");
        result.put("autoRetrySuggestion", "Retry affected transactions via PG-01 - historical success rate 91% for this failure class.");
        return result;
    }

    @GetMapping("/revenue-leakage")
    public List<Map<String, Object>> revenueLeakage() {
        return List.of(
                Map.of("type", "Unbilled add-ons", "accounts", 212, "impact", 310000),
                Map.of("type", "Rate plan mismatch", "accounts", 64, "impact", 140000),
                Map.of("type", "Expired promo still applied", "accounts", 39, "impact", 60000)
        );
    }

    @GetMapping("/billing-groups")
    public List<Map<String, Object>> billingGroups() {
        return List.of(
                Map.of("group", "Group A - Day 1", "accounts", 18400),
                Map.of("group", "Group B - Day 5", "accounts", 15900),
                Map.of("group", "Group C - Day 10", "accounts", 14200),
                Map.of("group", "Group D - Day 20", "accounts", 11800)
        );
    }

    @GetMapping("/revenue-forecast")
    public Map<String, Object> revenueForecast() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", List.of("This cycle", "Next cycle", "+2 cycles", "+3 cycles"));
        result.put("forecastLakh", List.of(210, 216, 223, 229));
        return result;
    }
}
