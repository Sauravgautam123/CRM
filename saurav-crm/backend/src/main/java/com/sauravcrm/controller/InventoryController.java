package com.sauravcrm.controller;

import com.sauravcrm.model.SimInventory;
import com.sauravcrm.model.Subscriber;
import com.sauravcrm.repository.SimInventoryRepository;
import com.sauravcrm.repository.SubscriberRepository;
import com.sauravcrm.util.ExcelUtil;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private static final Set<String> VALID_SIM_TYPES = Set.of("Physical SIM", "Micro SIM", "Nano SIM", "eSIM");
    private static final Set<String> VALID_STATUSES = Set.of("Available", "Assigned", "Reserved", "Blocked");
    private static final List<String> TEMPLATE_HEADERS = List.of(
        "msisdn", "imsi", "ki", "opc", "iccid", "simType", "status", "batchNumber", "vendor", "purchaseDate");

    private final SimInventoryRepository repository;
    private final SubscriberRepository subscriberRepository;

    public InventoryController(SimInventoryRepository repository, SubscriberRepository subscriberRepository) {
        this.repository = repository;
        this.subscriberRepository = subscriberRepository;
    }

    @GetMapping
    public List<SimInventory> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public SimInventory get(@PathVariable String id) {
        return repository.findById(id).orElseThrow(() -> new NoSuchElementException("Inventory item not found"));
    }

    @GetMapping("/search")
    public List<SimInventory> search(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) String status,
                                      @RequestParam(required = false) String simType) {
        return repository.search(blankToNull(q), blankToNull(status), blankToNull(simType));
    }

    @PostMapping
    public SimInventory create(@RequestBody Map<String, Object> body) {
        String imsi = str(body.get("imsi"));
        if (imsi == null || imsi.isBlank()) throw new IllegalArgumentException("IMSI is required.");
        if (repository.existsByImsi(imsi)) throw new IllegalStateException("Duplicate IMSI: " + imsi);

        String iccid = str(body.get("iccid"));
        if (iccid != null && !iccid.isBlank() && repository.existsByIccid(iccid))
            throw new IllegalStateException("Duplicate ICCID: " + iccid);

        String msisdn = str(body.get("msisdn"));
        if (msisdn != null && !msisdn.isBlank() && repository.existsByMsisdn(msisdn))
            throw new IllegalStateException("Duplicate MSISDN: " + msisdn);

        String simType = str(body.getOrDefault("simType", "Physical SIM"));
        if (!VALID_SIM_TYPES.contains(simType)) throw new IllegalArgumentException("Invalid simType: " + simType);
        String status = str(body.getOrDefault("status", "Available"));
        if (!VALID_STATUSES.contains(status)) throw new IllegalArgumentException("Invalid status: " + status);

        long count = repository.count();
        SimInventory item = new SimInventory();
        item.setId("INV-" + String.format("%04d", count + 1));
        item.setImsi(imsi);
        item.setKi(str(body.get("ki")));
        item.setOpc(str(body.get("opc")));
        item.setIccid(iccid);
        item.setMsisdn(msisdn);
        item.setSimType(simType);
        item.setStatus(status);
        item.setBatchNumber(str(body.get("batchNumber")));
        item.setVendor(str(body.get("vendor")));
        item.setPurchaseDate(parseDate(str(body.get("purchaseDate"))));
        item.setCreatedDate(LocalDateTime.now().toString());
        item.setUpdatedDate(LocalDateTime.now().toString());
        item.setCreatedBy("system");
        item.setUpdatedBy("system");
        return repository.save(item);
    }

    @PutMapping("/{id}")
    public SimInventory update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        SimInventory item = repository.findById(id).orElseThrow(() -> new NoSuchElementException("Inventory item not found"));
        if (body.containsKey("ki")) item.setKi(str(body.get("ki")));
        if (body.containsKey("opc")) item.setOpc(str(body.get("opc")));
        if (body.containsKey("simType")) {
            String simType = str(body.get("simType"));
            if (!VALID_SIM_TYPES.contains(simType)) throw new IllegalArgumentException("Invalid simType: " + simType);
            item.setSimType(simType);
        }
        if (body.containsKey("status")) {
            String status = str(body.get("status"));
            if (!VALID_STATUSES.contains(status)) throw new IllegalArgumentException("Invalid status: " + status);
            item.setStatus(status);
        }
        if (body.containsKey("batchNumber")) item.setBatchNumber(str(body.get("batchNumber")));
        if (body.containsKey("vendor")) item.setVendor(str(body.get("vendor")));
        if (body.containsKey("purchaseDate")) item.setPurchaseDate(parseDate(str(body.get("purchaseDate"))));
        item.setUpdatedDate(LocalDateTime.now().toString());
        item.setUpdatedBy("system");
        return repository.save(item);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        if (!repository.existsById(id)) throw new NoSuchElementException("Inventory item not found");
        repository.deleteById(id);
    }

    @PostMapping("/{id}/assign")
    public SimInventory assign(@PathVariable String id, @RequestBody Map<String, Object> body) {
        SimInventory item = repository.findById(id).orElseThrow(() -> new NoSuchElementException("Inventory item not found"));
        if (!"Available".equals(item.getStatus()))
            throw new IllegalStateException("SIM " + item.getImsi() + " is not Available (current status: " + item.getStatus() + ")");
        String subscriberId = str(body.get("subscriberId"));
        Subscriber subscriber = subscriberRepository.findById(subscriberId)
            .orElseThrow(() -> new NoSuchElementException("Subscriber not found"));

        item.setStatus("Assigned");
        item.setAssignedSubscriberId(subscriberId);
        if (item.getMsisdn() == null || item.getMsisdn().isBlank()) item.setMsisdn(subscriber.getMsisdn());
        item.setUpdatedDate(LocalDateTime.now().toString());
        return repository.save(item);
    }

    @PostMapping("/{id}/unassign")
    public SimInventory unassign(@PathVariable String id) {
        SimInventory item = repository.findById(id).orElseThrow(() -> new NoSuchElementException("Inventory item not found"));
        item.setStatus("Available");
        item.setAssignedSubscriberId(null);
        item.setUpdatedDate(LocalDateTime.now().toString());
        return repository.save(item);
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> downloadTemplate() throws IOException {
        byte[] bytes = ExcelUtil.buildTemplate("SIM_Inventory_Template", TEMPLATE_HEADERS, List.of(
            List.of("9810012345", "404101234567890", "00112233445566778899AABBCCDDEEFF", "AABBCCDDEEFF00112233445566778899",
                    "8991000012345678901", "Physical SIM", "Available", "BATCH-2026-01", "Vendor A", "2026-01-15")
        ));
        return excelResponse(bytes, "sim_inventory_template.xlsx");
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export() throws IOException {
        List<List<Object>> rows = new ArrayList<>();
        for (SimInventory s : repository.findAll()) {
            rows.add(List.of(nullToBlank(s.getMsisdn()), s.getImsi(), s.getKi(), s.getOpc(), nullToBlank(s.getIccid()),
                s.getSimType(), s.getStatus(), nullToBlank(s.getBatchNumber()), nullToBlank(s.getVendor()),
                s.getPurchaseDate() == null ? "" : s.getPurchaseDate().toString()));
        }
        return excelResponse(ExcelUtil.buildExport("SIM_Inventory", TEMPLATE_HEADERS, rows), "sim_inventory_export.xlsx");
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file) throws IOException {
        List<Map<String, String>> rows = ExcelUtil.readRows(file);
        int imported = 0, skipped = 0, failed = 0;
        List<String> errors = new ArrayList<>();
        Set<String> seenImsi = new HashSet<>();
        Set<String> seenIccid = new HashSet<>();
        Set<String> seenMsisdn = new HashSet<>();

        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                String imsi = blankToNull(row.get("imsi"));
                if (imsi == null) { skipped++; errors.add("Row " + rowNum + ": missing imsi, skipped"); continue; }
                String iccid = blankToNull(row.get("iccid"));
                String msisdn = blankToNull(row.get("msisdn"));

                if (seenImsi.contains(imsi) || repository.existsByImsi(imsi)) {
                    skipped++; errors.add("Row " + rowNum + ": duplicate IMSI '" + imsi + "', skipped"); continue;
                }
                if (iccid != null && (seenIccid.contains(iccid) || repository.existsByIccid(iccid))) {
                    skipped++; errors.add("Row " + rowNum + ": duplicate ICCID '" + iccid + "', skipped"); continue;
                }
                if (msisdn != null && (seenMsisdn.contains(msisdn) || repository.existsByMsisdn(msisdn))) {
                    skipped++; errors.add("Row " + rowNum + ": duplicate MSISDN '" + msisdn + "', skipped"); continue;
                }

                String simType = row.getOrDefault("simtype", "Physical SIM");
                if (simType == null || simType.isBlank()) simType = "Physical SIM";
                if (!VALID_SIM_TYPES.contains(simType)) { failed++; errors.add("Row " + rowNum + ": invalid simType '" + simType + "'"); continue; }
                String status = row.getOrDefault("status", "Available");
                if (status == null || status.isBlank()) status = "Available";
                if (!VALID_STATUSES.contains(status)) { failed++; errors.add("Row " + rowNum + ": invalid status '" + status + "'"); continue; }

                SimInventory item = new SimInventory();
                item.setId("INV-" + String.format("%04d", repository.count() + 1));
                item.setImsi(imsi);
                item.setKi(blankToNull(row.get("ki")));
                item.setOpc(blankToNull(row.get("opc")));
                item.setIccid(iccid);
                item.setMsisdn(msisdn);
                item.setSimType(simType);
                item.setStatus(status);
                item.setBatchNumber(blankToNull(row.get("batchnumber")));
                item.setVendor(blankToNull(row.get("vendor")));
                item.setPurchaseDate(parseDate(row.get("purchasedate")));
                item.setCreatedDate(LocalDateTime.now().toString());
                item.setUpdatedDate(LocalDateTime.now().toString());
                item.setCreatedBy("excel-import");
                item.setUpdatedBy("excel-import");
                repository.save(item);

                seenImsi.add(imsi);
                if (iccid != null) seenIccid.add(iccid);
                if (msisdn != null) seenMsisdn.add(msisdn);
                imported++;
            } catch (Exception e) {
                failed++;
                errors.add("Row " + rowNum + ": " + e.getMessage());
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalRows", rows.size());
        report.put("imported", imported);
        report.put("skipped", skipped);
        report.put("failed", failed);
        report.put("errors", errors);
        return report;
    }

    private ResponseEntity<byte[]> excelResponse(byte[] bytes, String filename) {
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(bytes);
    }

    private static String str(Object o) { return o == null ? null : String.valueOf(o); }
    private static String blankToNull(String s) { return (s == null || s.isBlank()) ? null : s; }
    private static String nullToBlank(String s) { return s == null ? "" : s; }
    private static LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s.trim()); } catch (Exception e) { return null; }
    }
}
