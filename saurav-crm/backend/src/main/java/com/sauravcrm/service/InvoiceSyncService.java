package com.sauravcrm.service;

import com.sauravcrm.model.Invoice;
import com.sauravcrm.model.InvoiceLineItem;
import com.sauravcrm.model.Subscriber;
import com.sauravcrm.model.Tariff;
import com.sauravcrm.repository.InvoiceRepository;
import com.sauravcrm.repository.TariffRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/**
 * Item 6/7: "When a Postpaid Customer is created, automatically the customer
 * should appear in the Invoice Module" / "Whenever Create Customer, automatically
 * insert into ... Invoice Customer Table ... Everything should remain synchronized."
 *
 * In this codebase Invoice already references Subscriber directly by subscriberId
 * in the same database/table set (see Invoice.subscriberId) - so there's no separate
 * "Invoice Customer Table" to duplicate into, and no duplicate-customer risk. What
 * was actually missing is the trigger: a postpaid subscriber didn't automatically
 * get an invoice record until someone manually created one. This service closes
 * that gap - the moment a subscriber is Postpaid, they show up under Invoices.
 */
@Service
public class InvoiceSyncService {

    private final InvoiceRepository invoiceRepository;
    private final TariffRepository tariffRepository;

    public InvoiceSyncService(InvoiceRepository invoiceRepository, TariffRepository tariffRepository) {
        this.invoiceRepository = invoiceRepository;
        this.tariffRepository = tariffRepository;
    }

    /**
     * Ensures a Postpaid subscriber has an invoice for the current billing cycle.
     * Safe to call repeatedly (create, update, SIM conversion completion) - it's a
     * no-op if the subscriber isn't Postpaid, or if a current-cycle invoice already
     * exists for them.
     */
    public Invoice ensureCurrentCycleInvoice(Subscriber sub) {
        if (sub == null || !"Postpaid".equalsIgnoreCase(sub.getType())) return null;

        String cycle = currentCycleLabel();
        List<Invoice> existing = invoiceRepository.findBySubscriberId(sub.getId());
        boolean alreadyHasThisCycle = existing.stream().anyMatch(inv -> cycle.equals(inv.getCycle()));
        if (alreadyHasThisCycle) return null;

        double amount = tariffRepository.findByNameIgnoreCase(sub.getPlan())
            .map(Tariff::getPrice)
            .orElse(0.0);

        Invoice invoice = new Invoice();
        long count = invoiceRepository.count();
        invoice.setId("INV-" + String.format("%05d", count + 1));
        invoice.setSubscriberId(sub.getId());
        invoice.setCustomerType("SUBSCRIBER");
        invoice.setCycle(cycle);
        invoice.setDueDate(LocalDate.now().plusDays(30).toString());
        invoice.setAmount(amount);
        invoice.setStatus("Unpaid");

        InvoiceLineItem lineItem = new InvoiceLineItem(
            (sub.getPlan() == null ? "Postpaid plan" : sub.getPlan()) + " - " + cycle, amount);
        lineItem.setInvoice(invoice);
        invoice.getLineItems().add(lineItem);

        return invoiceRepository.save(invoice);
    }

    private String currentCycleLabel() {
        LocalDate now = LocalDate.now();
        String month = now.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
        return month + " " + now.getYear(); // matches existing seed data format, e.g. "Jul 2026"
    }
}
