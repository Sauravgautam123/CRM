package com.sauravcrm.controller;

import com.sauravcrm.model.Invoice;
import com.sauravcrm.model.InvoiceLineItem;
import com.sauravcrm.model.Subscriber;
import com.sauravcrm.repository.InvoiceRepository;
import com.sauravcrm.repository.SubscriberRepository;
import com.sauravcrm.service.InvoiceSyncService;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Invoice module - integration point for the CRM.
 *
 * Per the requirements, this CRM assumes you already have a complete invoice system
 * (backend + frontend + DB). This controller exposes the same `invoices` table/shape
 * that Billing AI already reads from, with resellerId/customerType/externalReferenceId
 * added so it can be linked to Subscribers and Resellers.
 *
 * Two ways to actually integrate your existing system:
 *   1. If your invoice backend is a separate service: point the frontend's Invoice page
 *      (frontend/src/pages/Invoices.jsx) at your existing API base URL instead of this
 *      controller, and leave the nav/routing exactly as-is.
 *   2. If you want this CRM's database to be the source of truth: keep using this
 *      controller/table and have your existing invoice frontend call these endpoints,
 *      or import your existing invoice data into the `invoices` table below.
 *
 * Nothing here duplicates or redesigns your invoice UI - it only provides the
 * nav entry, routing, and REST shape needed to slot your system in.
 */
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceRepository invoiceRepository;
    private final SubscriberRepository subscriberRepository;
    private final InvoiceSyncService invoiceSyncService;

    public InvoiceController(InvoiceRepository invoiceRepository, SubscriberRepository subscriberRepository,
                              InvoiceSyncService invoiceSyncService) {
        this.invoiceRepository = invoiceRepository;
        this.subscriberRepository = subscriberRepository;
        this.invoiceSyncService = invoiceSyncService;
    }

    @GetMapping
    public List<Invoice> list(@RequestParam(required = false) String status,
                               @RequestParam(required = false) String subscriberId,
                               @RequestParam(required = false) String resellerId) {
        if (status != null && !status.isBlank()) return invoiceRepository.findByStatusIgnoreCase(status);
        if (subscriberId != null && !subscriberId.isBlank()) return invoiceRepository.findBySubscriberId(subscriberId);
        if (resellerId != null && !resellerId.isBlank()) return invoiceRepository.findByResellerId(resellerId);
        return invoiceRepository.findAll();
    }

    @GetMapping("/{id}")
    public Invoice get(@PathVariable String id) {
        return invoiceRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Invoice not found"));
    }

    @PostMapping
    public Invoice create(@RequestBody Invoice input) {
        if ((input.getSubscriberId() == null || input.getSubscriberId().isBlank())
                && (input.getResellerId() == null || input.getResellerId().isBlank())) {
            throw new IllegalArgumentException("Invoice must be linked to either a subscriberId or a resellerId.");
        }
        if (input.getId() == null || input.getId().isBlank()) {
            input.setId("INV-" + String.format("%05d", invoiceRepository.count() + 1));
        }
        if (input.getCustomerType() == null) {
            input.setCustomerType(input.getResellerId() != null ? "RESELLER" : "SUBSCRIBER");
        }
        if (input.getStatus() == null) input.setStatus("Unpaid");
        if (input.getLineItems() != null) {
            for (InvoiceLineItem li : input.getLineItems()) li.setInvoice(input);
        }
        return invoiceRepository.save(input);
    }

    @PutMapping("/{id}")
    public Invoice update(@PathVariable String id, @RequestBody Invoice updates) {
        Invoice inv = invoiceRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Invoice not found"));
        if (updates.getStatus() != null) inv.setStatus(updates.getStatus());
        if (updates.getDueDate() != null) inv.setDueDate(updates.getDueDate());
        if (updates.getAmount() != null) inv.setAmount(updates.getAmount());
        return invoiceRepository.save(inv);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        invoiceRepository.deleteById(id);
    }

    /**
     * Backfill: creates a current-cycle invoice for every Postpaid subscriber who
     * doesn't already have one. New subscribers get this automatically at creation
     * time (see InvoiceSyncService) - this endpoint is for subscribers that already
     * existed before that sync was added, or if one was ever missed.
     */
    @PostMapping("/sync-postpaid")
    public Map<String, Object> syncPostpaid() {
        List<Subscriber> postpaidSubs = subscriberRepository.findAll().stream()
            .filter(s -> "Postpaid".equalsIgnoreCase(s.getType()))
            .toList();

        int created = 0;
        for (Subscriber s : postpaidSubs) {
            if (invoiceSyncService.ensureCurrentCycleInvoice(s) != null) created++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("postpaidSubscribers", postpaidSubs.size());
        result.put("invoicesCreated", created);
        return result;
    }
}
