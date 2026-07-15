package com.sauravcrm.service;

import com.sauravcrm.model.Subscriber;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AiService {

    private final LlmService llmService;

    public AiService(LlmService llmService) {
        this.llmService = llmService;
    }

    public Map<String, Object> customer360(Subscriber s) {
        int churnRisk = Math.min(95, s.getOverdueCycles() * 22
                + (s.getTenureMonths() < 6 ? 25 : 0)
                + ("Suspended".equalsIgnoreCase(s.getStatus()) ? 30 : 5));
        int paymentRisk = Math.min(95, s.getOverdueCycles() * 28 + 5);
        String sentiment = s.getOverdueCycles() >= 2 ? "Negative" : s.getOverdueCycles() == 1 ? "Neutral" : "Positive";

        String nextBestOffer = "Loyalty data top-up";
        if ("Broadband".equalsIgnoreCase(s.getType()) && s.getAvgMonthlyUsageGb() > 500) {
            nextBestOffer = "Upgrade to higher-speed fiber plan";
        } else if ("Prepaid".equalsIgnoreCase(s.getType()) && s.getTenureMonths() < 3) {
            nextBestOffer = "Welcome bundle: bonus data for first 3 recharges";
        } else if (churnRisk > 50) {
            nextBestOffer = "Retention discount + free add-on";
        } else if (s.getAvgMonthlyUsageGb() > 15 && "Postpaid".equalsIgnoreCase(s.getType())) {
            nextBestOffer = "Family plan upgrade";
        }

        String note = s.getOverdueCycles() > 0
                ? s.getOverdueCycles() + " overdue cycle(s) on record. Recommend proactive dunning before next billing run."
                : "Account in good standing. No collections action needed.";

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subscriberId", s.getId());
        result.put("churnRisk", churnRisk);
        result.put("paymentRisk", paymentRisk);
        result.put("sentiment", sentiment);
        result.put("nextBestOffer", nextBestOffer);
        result.put("note", note);
        return result;
    }

    public Map<String, Object> riskScore(Subscriber s) {
        int score = (int) Math.min(900, 300 + s.getOverdueCycles() * 180 + ("Suspended".equalsIgnoreCase(s.getStatus()) ? 150 : 0));
        String band = score > 650 ? "High" : score > 400 ? "Medium" : "Low";
        int creditLimit = band.equals("High") ? 4000 : band.equals("Medium") ? 8500 : 15000;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subscriberId", s.getId());
        result.put("name", s.getName());
        result.put("score", score);
        result.put("band", band);
        result.put("creditLimit", creditLimit);
        return result;
    }

    public Map<String, Object> dunningAction(Subscriber s) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subscriberId", s.getId());
        result.put("name", s.getName());
        if (s.getOverdueCycles() >= 2) {
            result.put("action", "Escalation call, day 1");
            result.put("reason", "Two or more consecutive missed cycles");
        } else {
            result.put("action", "Friendly SMS reminder, day 2");
            result.put("reason", "Single overdue cycle, usually resolves after one nudge");
        }
        return result;
    }

    /** Postpaid activation/update rules. Returns list of validation errors (empty = valid). */
    public List<String> validatePostpaidRules(Subscriber s) {
        List<String> errors = new ArrayList<>();
        if (!"Postpaid".equalsIgnoreCase(s.getType())) return errors;

        if (s.getEmail() == null || s.getEmail().isBlank()) {
            errors.add("Email is required for postpaid subscribers.");
        } else if (!s.getEmail().contains("@")) {
            errors.add("Email format looks invalid.");
        }
        if (s.getAlternateNumber() == null || s.getAlternateNumber().isBlank()) {
            errors.add("Alternate contact number is required for postpaid subscribers.");
        }
        if (s.getOrganizationId() != null && !s.getOrganizationId().isBlank() && s.getOrganizationId().length() < 3) {
            errors.add("Organization ID looks too short - check the corporate account mapping.");
        }
        if (s.getCreditLimit() == null || s.getCreditLimit() <= 0) {
            errors.add("A credit limit must be assigned for postpaid subscribers (use AI risk scoring to suggest one).");
        }
        if (s.getBillingCycleDay() == null || s.getBillingCycleDay() < 1 || s.getBillingCycleDay() > 28) {
            errors.add("Billing cycle day must be between 1 and 28.");
        }
        return errors;
    }

    public Map<String, Object> simConversionEligibility(Subscriber s, String conversionType) {
        List<String> reasons = new ArrayList<>();
        boolean eligible = true;

        if ("PREPAID_TO_POSTPAID".equals(conversionType)) {
            if (s.getTenureMonths() < 3) { eligible = false; reasons.add("Less than 3 months tenure on record."); }
            if (s.getAvgMonthlyUsageGb() < 1) { reasons.add("Low usage - confirm the subscriber wants postpaid billing."); }
            if (eligible) reasons.add("Meets minimum tenure and usage profile for postpaid onboarding.");
        } else if ("POSTPAID_TO_PREPAID".equals(conversionType)) {
            if (s.getOverdueCycles() > 0) { eligible = false; reasons.add("Outstanding dues must be cleared before downgrade."); }
            else reasons.add("No dues outstanding - eligible for downgrade.");
        } else if ("SIM_SWAP".equals(conversionType)) {
            if ("Suspended".equalsIgnoreCase(s.getStatus())) { eligible = false; reasons.add("Account is suspended - resolve status before SIM swap."); }
            else reasons.add("Identity and account status verified for SIM swap.");
        } else if ("PHYSICAL_TO_ESIM".equals(conversionType)) {
            if ("Suspended".equalsIgnoreCase(s.getStatus())) { eligible = false; reasons.add("Account is suspended - resolve status before eSIM conversion."); }
            else reasons.add("Device eSIM compatibility should be confirmed with the customer before dispatch of the eSIM QR code.");
        } else if ("ESIM_TO_PHYSICAL".equals(conversionType)) {
            reasons.add("Physical SIM will be dispatched to the registered address - confirm address before approving.");
        } else {
            reasons.add("Unrecognized conversion type - manual review recommended.");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("eligible", eligible);
        result.put("notes", reasons);
        return result;
    }

    public String chatbotReply(String message) {
        String m = message.toLowerCase();
        String heuristic = "I can help with billing, recharge, plans, SIM conversion, or complaints. Could you tell me a bit more?";
        if (m.contains("bill")) heuristic = "Your latest bill reflects your base plan plus any extra usage or one-time fees this cycle. Want me to break down a specific invoice?";
        else if (m.contains("recharge") || m.contains("balance")) heuristic = "I can check your recharge history and balance. Share your subscriber ID or registered number.";
        else if (m.contains("plan")) heuristic = "You can view or change your plan under Tariff / Plan Management, or tell me your usage and I'll suggest the best fit.";
        else if (m.contains("sim") || m.contains("convert")) heuristic = "SIM conversion (prepaid to postpaid, postpaid to prepaid, or a SIM swap) can be raised from the SIM Conversion page - I'll check eligibility automatically.";
        else if (m.contains("complaint") || m.contains("issue") || m.contains("problem")) heuristic = "Sorry about that. I've logged a ticket and routed it to the right team - you'll get an update within 24 hours.";

        String llmResponse = llmService.generate(message,
                "You are a helpful, concise telecom customer support assistant. Answer in 1-2 short sentences about billing, recharge, plans, SIM conversion, or complaints.");
        return llmResponse != null ? llmResponse : heuristic;
    }

    public Map<String, Object> billSummary(String subscriberName, double amount, List<Map<String, Object>> lineItems) {
        StringBuilder lines = new StringBuilder();
        for (Map<String, Object> li : lineItems) {
            if (lines.length() > 0) lines.append("; ");
            lines.append(li.get("label")).append(": \u20b9").append(li.get("amount"));
        }
        String heuristic = "This bill totals \u20b9" + amount + " for " + subscriberName + ". It includes: " + lines +
                (lineItems.size() > 1
                        ? ". The extra charges beyond the base plan explain most of the difference from a typical month."
                        : ". This matches your regular plan price with no extra charges this cycle.");

        String llmResponse = llmService.generate(
                "Explain this phone/broadband bill in one short, friendly, plain-language paragraph (no jargon) for a customer named " + subscriberName + " with total amount " + amount + " and line items: " + lineItems,
                "You are a billing assistant for a telecom company. Explain charges simply and reassuringly.");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", llmResponse != null ? llmResponse : heuristic);
        result.put("source", llmResponse != null ? "llm" : "heuristic");
        return result;
    }
}
