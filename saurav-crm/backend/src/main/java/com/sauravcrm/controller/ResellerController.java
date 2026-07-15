package com.sauravcrm.controller;

import com.sauravcrm.model.BalanceTransaction;
import com.sauravcrm.model.Reseller;
import com.sauravcrm.repository.BalanceTransactionRepository;
import com.sauravcrm.repository.ResellerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/resellers")
public class ResellerController {

    private final ResellerRepository resellerRepository;
    private final BalanceTransactionRepository balanceTransactionRepository;

    public ResellerController(ResellerRepository resellerRepository, BalanceTransactionRepository balanceTransactionRepository) {
        this.resellerRepository = resellerRepository;
        this.balanceTransactionRepository = balanceTransactionRepository;
    }

    /** Single unified Reseller module - search + pagination. */
    @GetMapping
    public Page<Reseller> list(@RequestParam(required = false) String search,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        if (search != null && !search.isBlank()) {
            return resellerRepository
                .findByResellerNameContainingIgnoreCaseOrShopBusinessNameContainingIgnoreCaseOrMobileNumberContainingOrIdContainingIgnoreCase(
                    search, search, search, search, pageable);
        }
        return resellerRepository.findAll(pageable);
    }

    @GetMapping("/{id}")
    public Reseller get(@PathVariable String id) {
        return resellerRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Reseller not found"));
    }

    @PostMapping
    public Reseller create(@RequestBody Reseller input) {
        validate(input);
        long count = resellerRepository.count();
        input.setId("RS-" + String.format("%04d", count + 1));
        if (input.getStatus() == null || input.getStatus().isBlank()) input.setStatus("Active");
        if (input.getCommissionRate() == null) input.setCommissionRate(6.0);
        applyDiscountCalc(input, input.getTotalAmount(), input.getDiscountPct());
        input.setCreatedAt(LocalDateTime.now().toString());
        input.setUpdatedAt(LocalDateTime.now().toString());
        Reseller saved = resellerRepository.save(input);

        // "Amount to Purchase / Wallet Recharge" from the create form seeds the opening wallet balance.
        if (saved.getWalletBalance() != null && saved.getWalletBalance() > 0) {
            recordTransaction(saved.getId(), "OPENING_RECHARGE", saved.getWalletBalance(), saved.getWalletBalance(), "Opening wallet recharge at reseller creation");
        }
        return saved;
    }

    @PutMapping("/{id}")
    public Reseller update(@PathVariable String id, @RequestBody Reseller updates) {
        Reseller r = resellerRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Reseller not found"));
        if (updates.getResellerName() != null) r.setResellerName(updates.getResellerName());
        if (updates.getShopBusinessName() != null) r.setShopBusinessName(updates.getShopBusinessName());
        if (updates.getOwnerName() != null) r.setOwnerName(updates.getOwnerName());
        if (updates.getMobileNumber() != null) r.setMobileNumber(updates.getMobileNumber());
        if (updates.getEmail() != null) r.setEmail(updates.getEmail());
        if (updates.getGroupName() != null) r.setGroupName(updates.getGroupName());
        if (updates.getAddress() != null) r.setAddress(updates.getAddress());
        if (updates.getCity() != null) r.setCity(updates.getCity());
        if (updates.getState() != null) r.setState(updates.getState());
        if (updates.getCountry() != null) r.setCountry(updates.getCountry());
        if (updates.getPinCode() != null) r.setPinCode(updates.getPinCode());
        if (updates.getGstNumber() != null) r.setGstNumber(updates.getGstNumber());
        if (updates.getPanNumber() != null) r.setPanNumber(updates.getPanNumber());
        if (updates.getCreditLimit() != null) r.setCreditLimit(updates.getCreditLimit());
        if (updates.getPaymentTerms() != null) r.setPaymentTerms(updates.getPaymentTerms());
        if (updates.getStatus() != null) r.setStatus(updates.getStatus());
        if (updates.getNotes() != null) r.setNotes(updates.getNotes());

        // Item 4: Discount Amount / Final Payable Amount are always derived - recalculate
        // whenever either input to the formula changes.
        if (updates.getTotalAmount() != null || updates.getDiscountPct() != null) {
            Double totalAmount = updates.getTotalAmount() != null ? updates.getTotalAmount() : r.getTotalAmount();
            Double discountPct = updates.getDiscountPct() != null ? updates.getDiscountPct() : r.getDiscountPct();
            applyDiscountCalc(r, totalAmount, discountPct);
        }

        r.setUpdatedAt(LocalDateTime.now().toString());
        validate(r);
        return resellerRepository.save(r);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        if (!resellerRepository.existsById(id)) throw new NoSuchElementException("Reseller not found");
        resellerRepository.deleteById(id);
    }

    @GetMapping("/sales-report")
    public Map<String, Object> salesReport() {
        List<Reseller> all = resellerRepository.findAll();
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("summary", summarize(all));
        report.put("topPerformers", all.stream()
                .sorted((a, b) -> Double.compare(b.getMonthlySales(), a.getMonthlySales()))
                .limit(5).toList());

        Map<String, Double> byRegion = new LinkedHashMap<>();
        for (Reseller r : all) if (r.getState() != null) byRegion.merge(r.getState(), r.getMonthlySales(), Double::sum);
        report.put("byRegion", byRegion);
        return report;
    }

    /** CBM: reseller wallet balance top-up / debit */
    @PostMapping("/{id}/topup")
    public Map<String, Object> topup(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Reseller reseller = resellerRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Reseller not found"));
        double amount = Double.parseDouble(String.valueOf(body.getOrDefault("amount", 0)));
        String type = String.valueOf(body.getOrDefault("type", "TOPUP"));

        double currentBalance = reseller.getWalletBalance() == null ? 0.0 : reseller.getWalletBalance();
        double newBalance = "DEBIT".equalsIgnoreCase(type) ? currentBalance - amount : currentBalance + amount;
        reseller.setWalletBalance(newBalance);
        reseller.setUpdatedAt(LocalDateTime.now().toString());
        resellerRepository.save(reseller);

        BalanceTransaction txn = recordTransaction(id, type.toUpperCase(), amount, newBalance, String.valueOf(body.getOrDefault("note", "")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("resellerId", id);
        result.put("walletBalance", newBalance);
        result.put("transaction", txn);
        return result;
    }

    @GetMapping("/{id}/balance-history")
    public List<BalanceTransaction> balanceHistory(@PathVariable String id) {
        return balanceTransactionRepository.findByOwnerTypeAndOwnerIdOrderByIdDesc("RESELLER", id);
    }

    private BalanceTransaction recordTransaction(String resellerId, String type, double amount, double balanceAfter, String note) {
        BalanceTransaction txn = new BalanceTransaction();
        txn.setOwnerType("RESELLER");
        txn.setOwnerId(resellerId);
        txn.setType(type);
        txn.setAmount(amount);
        txn.setBalanceAfter(balanceAfter);
        txn.setTimestamp(LocalDateTime.now().toString());
        txn.setNote(note);
        return balanceTransactionRepository.save(txn);
    }

    /**
     * Item 4's core rule: Discount Amount and Final Payable Amount are always derived,
     * never entered manually. Example: amount 10000, discount 15% -> discount 1500, payable 8500.
     */
    private void applyDiscountCalc(Reseller r, Double totalAmount, Double discountPct) {
        r.setTotalAmount(totalAmount);
        r.setDiscountPct(discountPct);
        if (totalAmount == null || discountPct == null) {
            r.setDiscountAmount(null);
            r.setFinalPayableAmount(null);
            return;
        }
        double discountAmount = round2(totalAmount * discountPct / 100.0);
        r.setDiscountAmount(discountAmount);
        r.setFinalPayableAmount(round2(totalAmount - discountAmount));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private void validate(Reseller r) {
        List<String> errors = new ArrayList<>();
        if (r.getResellerName() == null || r.getResellerName().isBlank()) errors.add("Reseller Name is required.");
        if (r.getMobileNumber() == null || r.getMobileNumber().isBlank()) errors.add("Mobile Number is required.");
        else if (!r.getMobileNumber().matches("\\d{10}")) errors.add("Mobile Number must be exactly 10 digits.");
        if (r.getEmail() != null && !r.getEmail().isBlank() && !r.getEmail().contains("@")) errors.add("Email format looks invalid.");
        if (r.getGstNumber() != null && !r.getGstNumber().isBlank() && r.getGstNumber().length() != 15) errors.add("GST Number must be 15 characters.");
        if (r.getPanNumber() != null && !r.getPanNumber().isBlank() && r.getPanNumber().length() != 10) errors.add("PAN Number must be 10 characters.");
        if (r.getPinCode() != null && !r.getPinCode().isBlank() && !r.getPinCode().matches("\\d{4,6}")) errors.add("PIN Code looks invalid.");
        if (r.getCreditLimit() != null && r.getCreditLimit() < 0) errors.add("Credit Limit cannot be negative.");
        if (r.getDiscountPct() != null && (r.getDiscountPct() < 0 || r.getDiscountPct() > 100)) errors.add("Discount % must be between 0 and 100.");
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join(" ", errors));
    }

    private Map<String, Object> summarize(List<Reseller> list) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("count", list.size());
        summary.put("totalSales", list.stream().mapToDouble(Reseller::getMonthlySales).sum());
        summary.put("totalActivations", list.stream().mapToInt(Reseller::getActivations).sum());
        summary.put("totalCommission", list.stream().mapToDouble(r -> r.getMonthlySales() * r.getCommissionRate() / 100).sum());
        summary.put("totalWalletBalance", list.stream().mapToDouble(r -> r.getWalletBalance() == null ? 0.0 : r.getWalletBalance()).sum());
        summary.put("activeCount", list.stream().filter(r -> "Active".equalsIgnoreCase(r.getStatus())).count());
        return summary;
    }
}
