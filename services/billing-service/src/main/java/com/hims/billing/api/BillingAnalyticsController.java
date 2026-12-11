package com.hims.billing.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.billing.application.BillingAnalyticsService;
import com.hims.billing.domain.model.Bill;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * M04 Billing extensions controller: bill ledger view, apply-advance bridge,
 * payment receipt lookup, cashier day-close summary, and revenue/collection analytics.
 */
@RestController
@RequestMapping("/api/v1")
public class BillingAnalyticsController {

    private final BillingAnalyticsService service;

    public BillingAnalyticsController(BillingAnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/bills/{billId}/ledger")
    public List<Map<String, Object>> billLedger(@PathVariable long billId) {
        return service.billLedger(billId);
    }

    @PostMapping("/bills/{billId}/apply-advance")
    public Bill applyAdvance(@PathVariable long billId, @RequestBody JsonNode body) {
        BigDecimal amount = body != null && body.hasNonNull("amount") ? body.path("amount").decimalValue() : null;
        return service.applyAdvanceToBill(billId, amount);
    }

    @GetMapping("/payments/{paymentId}/receipt")
    public Map<String, Object> paymentReceipt(@PathVariable long paymentId) {
        return service.paymentReceipt(paymentId);
    }

    @GetMapping("/billing/day-close")
    public Map<String, Object> dayClose(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) Long cashierId) {
        return service.dayCloseSummary(date, cashierId);
    }

    @GetMapping({"/billing/analytics/revenue", "/billing/analytics/collection"})
    public Map<String, Object> analytics(
            @RequestParam(defaultValue = "DAILY") String period,
            @RequestParam(defaultValue = "30") int days) {
        return service.analytics(period, days);
    }
}
