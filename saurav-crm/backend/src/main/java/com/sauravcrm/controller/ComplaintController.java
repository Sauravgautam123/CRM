package com.sauravcrm.controller;

import com.sauravcrm.model.Complaint;
import com.sauravcrm.repository.ComplaintRepository;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private static final Set<String> VALID_TYPES = Set.of(
        "Internet", "Voice Call", "SMS", "Recharge", "Top-up", "Billing", "Invoice",
        "SIM", "Network", "VAS", "Roaming", "Others");
    private static final Set<String> VALID_PRIORITIES = Set.of("Low", "Medium", "High", "Critical");
    private static final List<String> STATUS_FLOW = List.of("Open", "Assigned", "In Progress", "Pending Customer", "Resolved", "Closed");
    private static final Set<String> OPEN_STATUSES = Set.of("Open", "Assigned", "In Progress", "Pending Customer");
    private static final Map<String, Integer> SLA_HOURS_BY_PRIORITY = Map.of("Critical", 4, "High", 8, "Medium", 24, "Low", 72);

    private final ComplaintRepository repository;

    public ComplaintController(ComplaintRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Complaint> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Complaint get(@PathVariable String id) {
        return repository.findById(id).orElseThrow(() -> new NoSuchElementException("Complaint not found"));
    }

    @GetMapping("/search")
    public List<Complaint> search(@RequestParam(required = false) String q, @RequestParam(required = false) String status,
                                   @RequestParam(required = false) String priority, @RequestParam(required = false) String complaintType) {
        return repository.search(blankToNull(q), blankToNull(status), blankToNull(priority), blankToNull(complaintType));
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        List<Complaint> all = repository.findAll();
        Map<String, Long> byType = new LinkedHashMap<>();
        Map<String, Long> byPriority = new LinkedHashMap<>();
        Map<LocalDate, Long> byDate = new TreeMap<>();
        long open = 0, assigned = 0, inProgress = 0, pendingCustomer = 0, resolved = 0, closed = 0, slaBreached = 0;

        for (Complaint c : all) {
            byType.merge(c.getComplaintType(), 1L, Long::sum);
            byPriority.merge(c.getPriority(), 1L, Long::sum);
            LocalDate created = parseDate(c.getCreatedDate());
            if (created != null) byDate.merge(created, 1L, Long::sum);

            switch (c.getStatus()) {
                case "Open" -> open++;
                case "Assigned" -> assigned++;
                case "In Progress" -> inProgress++;
                case "Pending Customer" -> pendingCustomer++;
                case "Resolved" -> resolved++;
                case "Closed" -> closed++;
                default -> {}
            }
            if (isSlaBreached(c)) slaBreached++;
        }

        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate from = LocalDate.now().minusDays(13);
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        for (LocalDate d = from; !d.isAfter(LocalDate.now()); d = d.plusDays(1)) {
            trend.add(Map.of("date", d.format(fmt), "count", byDate.getOrDefault(d, 0L)));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("open", open);
        result.put("assigned", assigned);
        result.put("inProgress", inProgress);
        result.put("pendingCustomer", pendingCustomer);
        result.put("resolved", resolved);
        result.put("closed", closed);
        result.put("slaBreached", slaBreached);
        result.put("byType", byType);
        result.put("byPriority", byPriority);
        result.put("trend", trend);
        return result;
    }

    @PostMapping
    public Complaint create(@RequestBody Map<String, Object> body) {
        String complaintType = str(body.get("complaintType"));
        if (complaintType == null || !VALID_TYPES.contains(complaintType))
            throw new IllegalArgumentException("Invalid or missing complaintType: " + complaintType);
        String priority = str(body.getOrDefault("priority", "Medium"));
        if (!VALID_PRIORITIES.contains(priority)) throw new IllegalArgumentException("Invalid priority: " + priority);

        long count = repository.count();
        Complaint c = new Complaint();
        c.setId("CMP-" + String.format("%06d", count + 1));
        c.setSubscriberId(str(body.get("subscriberId")));
        c.setMsisdn(str(body.get("msisdn")));
        c.setComplaintType(complaintType);
        c.setDescription(str(body.get("description")));
        c.setAssignedEngineer(str(body.get("assignedEngineer")));
        c.setPriority(priority);
        c.setStatus(str(body.getOrDefault("status", "Open")));
        c.setSlaHours(SLA_HOURS_BY_PRIORITY.get(priority));
        c.setCreatedDate(LocalDateTime.now().toString());
        c.setUpdatedDate(LocalDateTime.now().toString());
        c.setCreatedBy("system");
        c.setUpdatedBy("system");
        return repository.save(c);
    }

    @PutMapping("/{id}")
    public Complaint update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Complaint c = repository.findById(id).orElseThrow(() -> new NoSuchElementException("Complaint not found"));
        if (body.containsKey("complaintType")) {
            String type = str(body.get("complaintType"));
            if (!VALID_TYPES.contains(type)) throw new IllegalArgumentException("Invalid complaintType: " + type);
            c.setComplaintType(type);
        }
        if (body.containsKey("priority")) {
            String priority = str(body.get("priority"));
            if (!VALID_PRIORITIES.contains(priority)) throw new IllegalArgumentException("Invalid priority: " + priority);
            c.setPriority(priority);
            c.setSlaHours(SLA_HOURS_BY_PRIORITY.get(priority));
        }
        if (body.containsKey("status")) {
            String status = str(body.get("status"));
            if (!STATUS_FLOW.contains(status)) throw new IllegalArgumentException("Invalid status: " + status);
            c.setStatus(status);
            if ("Closed".equals(status) && c.getClosedDate() == null) c.setClosedDate(LocalDateTime.now().toString());
        }
        if (body.containsKey("assignedEngineer")) c.setAssignedEngineer(str(body.get("assignedEngineer")));
        if (body.containsKey("description")) c.setDescription(str(body.get("description")));
        if (body.containsKey("resolution")) c.setResolution(str(body.get("resolution")));
        c.setUpdatedDate(LocalDateTime.now().toString());
        c.setUpdatedBy("system");
        return repository.save(c);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        if (!repository.existsById(id)) throw new NoSuchElementException("Complaint not found");
        repository.deleteById(id);
    }

    private boolean isSlaBreached(Complaint c) {
        if (!OPEN_STATUSES.contains(c.getStatus()) || c.getSlaHours() == null) return false;
        LocalDateTime created = parseDateTime(c.getCreatedDate());
        if (created == null) return false;
        return LocalDateTime.now().isAfter(created.plusHours(c.getSlaHours()));
    }

    private static String str(Object o) { return o == null ? null : String.valueOf(o); }
    private static String blankToNull(String s) { return (s == null || s.isBlank()) ? null : s; }
    private static LocalDate parseDate(String s) {
        LocalDateTime dt = parseDateTime(s);
        return dt == null ? null : dt.toLocalDate();
    }
    private static LocalDateTime parseDateTime(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDateTime.parse(s); } catch (Exception e) { return null; }
    }
}
