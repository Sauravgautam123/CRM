package com.sauravcrm.controller;

import com.sauravcrm.model.Tariff;
import com.sauravcrm.repository.TariffRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/tariffs")
public class TariffController {

    private final TariffRepository tariffRepository;

    public TariffController(TariffRepository tariffRepository) {
        this.tariffRepository = tariffRepository;
    }

    @GetMapping
    public List<Tariff> list(@RequestParam(required = false) String category) {
        if (category != null && !category.isBlank()) return tariffRepository.findByCategoryIgnoreCase(category);
        return tariffRepository.findAll();
    }

    /** Plans/tariffs a customer can actually be signed up on - Active only. */
    @GetMapping("/selectable")
    public List<Tariff> selectable(@RequestParam(required = false) String category) {
        List<Tariff> active = tariffRepository.findByStatus("Active");
        if (category == null || category.isBlank()) return active;
        return active.stream().filter(t -> category.equalsIgnoreCase(t.getCategory())).toList();
    }

    @PostMapping
    public Tariff create(@RequestBody Tariff input) {
        long count = tariffRepository.count();
        input.setId("TP-" + String.format("%02d", count + 1));
        // Every new plan starts as Draft, regardless of what's posted - it only
        // becomes selectable after an explicit Activate action (item 2).
        input.setStatus("Draft");
        return tariffRepository.save(input);
    }

    @PutMapping("/{id}")
    public Tariff update(@PathVariable String id, @RequestBody Tariff updates) {
        Tariff t = tariffRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Tariff not found"));
        if (updates.getName() != null) t.setName(updates.getName());
        if (updates.getPrice() != null) t.setPrice(updates.getPrice());
        if (updates.getValidityDays() != null) t.setValidityDays(updates.getValidityDays());
        if (updates.getDataGb() != null) t.setDataGb(updates.getDataGb());
        if (updates.getVoice() != null) t.setVoice(updates.getVoice());
        if (updates.getSms() != null) t.setSms(updates.getSms());
        if (updates.getSpeedMbps() != null) t.setSpeedMbps(updates.getSpeedMbps());
        // Status is changed only via /activate /deactivate /archive below, never
        // through this generic update, so the workflow can't be bypassed.
        return tariffRepository.save(t);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        tariffRepository.deleteById(id);
    }

    /** Draft -> Active. The frontend shows a confirmation popup before calling this. */
    @PostMapping("/{id}/activate")
    public Tariff activate(@PathVariable String id) {
        Tariff t = tariffRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Tariff not found"));
        if ("Archived".equals(t.getStatus())) {
            throw new IllegalStateException("Plan " + t.getId() + " is archived and cannot be reactivated - create a new plan instead.");
        }
        t.setStatus("Active");
        return tariffRepository.save(t);
    }

    /** Active -> Inactive. Keeps the plan's data but removes it from the selectable list. */
    @PostMapping("/{id}/deactivate")
    public Tariff deactivate(@PathVariable String id) {
        Tariff t = tariffRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Tariff not found"));
        if (!"Active".equals(t.getStatus())) {
            throw new IllegalStateException("Only an Active plan can be deactivated (current status: " + t.getStatus() + ")");
        }
        t.setStatus("Inactive");
        return tariffRepository.save(t);
    }

    /** Draft/Active/Inactive -> Archived. Terminal - an archived plan can never be reactivated. */
    @PostMapping("/{id}/archive")
    public Tariff archive(@PathVariable String id) {
        Tariff t = tariffRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Tariff not found"));
        t.setStatus("Archived");
        return tariffRepository.save(t);
    }
}
