package com.sauravcrm.controller;

import com.sauravcrm.model.BalanceTransaction;
import com.sauravcrm.model.Subscriber;
import com.sauravcrm.repository.BalanceTransactionRepository;
import com.sauravcrm.repository.SubscriberRepository;
import com.sauravcrm.service.AiService;
import com.sauravcrm.service.InvoiceSyncService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/subscribers")
public class SubscriberController {

    private final SubscriberRepository subscriberRepository;
    private final BalanceTransactionRepository balanceTransactionRepository;
    private final AiService aiService;
    private final InvoiceSyncService invoiceSyncService;

    public SubscriberController(SubscriberRepository subscriberRepository,
                                 BalanceTransactionRepository balanceTransactionRepository,
                                 AiService aiService,
                                 InvoiceSyncService invoiceSyncService) {
        this.subscriberRepository = subscriberRepository;
        this.balanceTransactionRepository = balanceTransactionRepository;
        this.aiService = aiService;
        this.invoiceSyncService = invoiceSyncService;
    }

    @GetMapping
    public List<Subscriber> list(@RequestParam(required = false) String search,
                                  @RequestParam(required = false) String type,
                                  @RequestParam(required = false) String status) {
        List<Subscriber> subs;
        if (search != null && !search.isBlank()) {
            subs = subscriberRepository.findByNameContainingIgnoreCaseOrMsisdnContainingOrIdContainingIgnoreCase(search, search, search);
        } else {
            subs = subscriberRepository.findAll();
        }
        if (type != null && !type.isBlank()) subs.removeIf(s -> !type.equalsIgnoreCase(s.getType()));
        if (status != null && !status.isBlank()) subs.removeIf(s -> !status.equalsIgnoreCase(s.getStatus()));
        return subs;
    }

    @GetMapping("/{id}")
    public Subscriber get(@PathVariable String id) {
        return subscriberRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Subscriber not found"));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Subscriber input) {
        long count = subscriberRepository.count();
        input.setId("SUB-" + (1001 + count));
        if (input.getStatus() == null) input.setStatus("Active");

        List<String> errors = aiService.validatePostpaidRules(input);
        Subscriber saved = subscriberRepository.save(input);

        // Item 6/7: a postpaid subscriber automatically appears in the Invoice module
        // the moment they're created - no manual invoice creation needed.
        invoiceSyncService.ensureCurrentCycleInvoice(saved);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subscriber", saved);
        result.put("postpaidRuleWarnings", errors);
        return result;
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable String id, @RequestBody Map<String, Object> updates) {
        Subscriber sub = subscriberRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Subscriber not found"));
        applyUpdates(sub, updates);
        List<String> errors = aiService.validatePostpaidRules(sub);
        Subscriber saved = subscriberRepository.save(sub);

        // Covers plan changes and any other update that might newly qualify a
        // postpaid subscriber for a current-cycle invoice (safe no-op otherwise).
        invoiceSyncService.ensureCurrentCycleInvoice(saved);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subscriber", saved);
        result.put("postpaidRuleWarnings", errors);
        return result;
    }

    @GetMapping("/{id}/ai-360")
    public Map<String, Object> ai360(@PathVariable String id) {
        Subscriber sub = subscriberRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Subscriber not found"));
        return aiService.customer360(sub);
    }

    @GetMapping("/{id}/postpaid-rules")
    public Map<String, Object> postpaidRules(@PathVariable String id) {
        Subscriber sub = subscriberRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Subscriber not found"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("errors", aiService.validatePostpaidRules(sub));
        return result;
    }

    /** CBM: prepaid balance recharge / debit */
    @PostMapping("/{id}/recharge")
    public Map<String, Object> recharge(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Subscriber sub = subscriberRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Subscriber not found"));
        double amount = Double.parseDouble(String.valueOf(body.getOrDefault("amount", 0)));
        String type = String.valueOf(body.getOrDefault("type", "RECHARGE")); // RECHARGE or DEBIT

        double newBalance = "DEBIT".equalsIgnoreCase(type) ? sub.getBalance() - amount : sub.getBalance() + amount;
        sub.setBalance(newBalance);
        subscriberRepository.save(sub);

        BalanceTransaction txn = new BalanceTransaction();
        txn.setOwnerType("SUBSCRIBER");
        txn.setOwnerId(id);
        txn.setType(type.toUpperCase());
        txn.setAmount(amount);
        txn.setBalanceAfter(newBalance);
        txn.setTimestamp(LocalDateTime.now().toString());
        txn.setNote(String.valueOf(body.getOrDefault("note", "")));
        balanceTransactionRepository.save(txn);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subscriberId", id);
        result.put("balance", newBalance);
        result.put("transaction", txn);
        return result;
    }

    @GetMapping("/{id}/balance-history")
    public List<BalanceTransaction> balanceHistory(@PathVariable String id) {
        return balanceTransactionRepository.findByOwnerTypeAndOwnerIdOrderByIdDesc("SUBSCRIBER", id);
    }

    private void applyUpdates(Subscriber sub, Map<String, Object> updates) {
        if (updates.containsKey("name")) sub.setName((String) updates.get("name"));
        if (updates.containsKey("plan")) sub.setPlan((String) updates.get("plan"));
        if (updates.containsKey("status")) sub.setStatus((String) updates.get("status"));
        if (updates.containsKey("email")) sub.setEmail((String) updates.get("email"));
        if (updates.containsKey("alternateNumber")) sub.setAlternateNumber((String) updates.get("alternateNumber"));
        if (updates.containsKey("organizationId")) sub.setOrganizationId((String) updates.get("organizationId"));
        if (updates.containsKey("creditLimit")) sub.setCreditLimit(Double.parseDouble(String.valueOf(updates.get("creditLimit"))));
        if (updates.containsKey("billingCycleDay")) sub.setBillingCycleDay(Integer.parseInt(String.valueOf(updates.get("billingCycleDay"))));
        if (updates.containsKey("address")) sub.setAddress((String) updates.get("address"));
    }
}
