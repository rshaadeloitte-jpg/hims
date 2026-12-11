package com.hims.billing.application;

import com.hims.billing.application.exceptions.BillingEntityNotFoundException;
import com.hims.billing.application.exceptions.InvalidBillingRequestException;
import com.hims.billing.domain.model.Bill;
import com.hims.billing.domain.model.BillPaymentLedger;
import com.hims.billing.domain.model.CreditNote;
import com.hims.billing.domain.model.DebitNote;
import com.hims.billing.domain.repository.DebitNoteRepository;
import com.hims.payments.application.PaymentService;
import com.hims.payments.domain.model.Payment;
import com.hims.payments.domain.model.PaymentModeDetail;
import com.hims.payments.domain.repository.PaymentModeDetailRepository;
import com.hims.payments.domain.repository.PaymentRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * M04 Billing operations & analytics: bill ledger view, apply-advance bridge,
 * payment receipt lookup, cashier day-close summary, and revenue/collection analytics.
 */
@Service
public class BillingAnalyticsService {

    private static final Map<Integer, String> MODE_NAMES = Map.of(
            1, "CASH",
            2, "CARD",
            3, "CHEQUE",
            4, "UPI",
            7, "ADVANCE"
    );

    private final BillingService billingService;
    private final BillPaymentLedgerService ledgerService;
    private final DebitNoteRepository debitNoteRepository;
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final PaymentModeDetailRepository modeRepository;
    private final JdbcTemplate jdbc;

    public BillingAnalyticsService(
            BillingService billingService,
            BillPaymentLedgerService ledgerService,
            DebitNoteRepository debitNoteRepository,
            PaymentService paymentService,
            PaymentRepository paymentRepository,
            PaymentModeDetailRepository modeRepository,
            JdbcTemplate jdbc) {
        this.billingService = billingService;
        this.ledgerService = ledgerService;
        this.debitNoteRepository = debitNoteRepository;
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.modeRepository = modeRepository;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> billLedger(long billId) {
        Bill bill = billingService.get(billId);
        List<Map<String, Object>> entries = new ArrayList<>();

        for (BillPaymentLedger row : ledgerService.listForBill(billId)) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("entryId", row.getLedgerId());
            e.put("billId", billId);
            e.put("entryType", normalizeLedgerType(row.getEventType()));
            e.put("amount", zeroIfNull(row.getPaidSelf()).add(zeroIfNull(row.getPaidNonSelf())));
            e.put("runningBalance", zeroIfNull(row.getBalanceSelf()).add(zeroIfNull(row.getBalanceNonSelf())));
            e.put("reference", row.getSourceRef());
            e.put("remarks", row.getNotes());
            String ts = row.getAddedDatetime() != null ? row.getAddedDatetime().toInstant().toString() : null;
            e.put("entryDate", ts);
            e.put("createdAt", ts);
            entries.add(e);
        }

        for (CreditNote cn : billingService.creditNotesForBill(billId)) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("entryId", cn.getCreditNoteId());
            e.put("billId", billId);
            e.put("entryType", "CREDIT_NOTE");
            e.put("amount", cn.getAmount());
            e.put("runningBalance", zeroIfNull(bill.getBalanceSelf()).add(zeroIfNull(bill.getBalanceNonSelf())));
            e.put("reference", "CN-" + cn.getCreditNoteId());
            e.put("remarks", cn.getReason());
            String ts = cn.getAddedDatetime() != null ? cn.getAddedDatetime().toInstant().toString() : null;
            e.put("entryDate", ts);
            e.put("createdAt", ts);
            entries.add(e);
        }

        for (DebitNote dn : debitNoteRepository.findByBillId(billId)) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("entryId", dn.getDebitNoteId());
            e.put("billId", billId);
            e.put("entryType", "DEBIT_NOTE");
            e.put("amount", dn.getAmount());
            e.put("runningBalance", zeroIfNull(bill.getBalanceSelf()).add(zeroIfNull(bill.getBalanceNonSelf())));
            e.put("reference", "DN-" + dn.getDebitNoteId());
            e.put("remarks", dn.getReason());
            String ts = dn.getAddedDatetime() != null ? dn.getAddedDatetime().toInstant().toString() : null;
            e.put("entryDate", ts);
            e.put("createdAt", ts);
            entries.add(e);
        }

        entries.sort(Comparator.comparing(m -> String.valueOf(m.getOrDefault("createdAt", "")), Comparator.reverseOrder()));
        return entries;
    }

    @Transactional
    public Bill applyAdvanceToBill(long billId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidBillingRequestException("BILL_REQ_INVALID", "amount must be > 0");
        }
        Bill bill = billingService.get(billId);
        paymentService.pay(billId, bill.getPatientId(), amount, List.of(), true);
        return billingService.get(billId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> paymentReceipt(long paymentId) {
        Payment p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BillingEntityNotFoundException("NOT_FOUND", "Payment not found: " + paymentId));
        List<PaymentModeDetail> modes = modeRepository.findByPaymentIdOrderByModeDetailIdAsc(paymentId);
        String method = modes.isEmpty()
                ? "CASH"
                : modes.stream()
                        .map(m -> MODE_NAMES.getOrDefault(m.getMode() == null ? 1 : m.getMode().intValue(), "OTHER"))
                        .distinct()
                        .reduce((a, b) -> a + "+" + b)
                        .orElse("CASH");

        Map<String, Object> receipt = new LinkedHashMap<>();
        receipt.put("receiptId", p.getPaymentId());
        receipt.put("paymentId", p.getPaymentId());
        receipt.put("billId", p.getBillId());
        receipt.put("receiptNo", "RCPT-" + String.format("%06d", p.getPaymentId()));
        receipt.put("amount", p.getAmount());
        receipt.put("paymentMethod", method);
        receipt.put("generatedAt", p.getAddedDatetime() != null ? p.getAddedDatetime().toInstant().toString() : null);
        return receipt;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dayCloseSummary(String dateRaw, Long cashierId) {
        LocalDate date = parseDateOrToday(dateRaw);
        Timestamp from = Timestamp.valueOf(date.atStartOfDay());
        Timestamp to = Timestamp.valueOf(date.plusDays(1).atStartOfDay());

        Map<String, Object> billRow = jdbc.queryForMap("""
                SELECT COUNT(*) AS total_bills,
                       COALESCE(SUM(total_amount), 0) AS total_amount,
                       COALESCE(SUM(concession_amount), 0) AS total_concession
                FROM ihms_billing.t_bill
                WHERE is_cancelled = FALSE
                  AND added_datetime >= ? AND added_datetime < ?
                """, from, to);

        BigDecimal totalPayments = jdbc.queryForObject("""
                SELECT COALESCE(SUM(amount), 0)
                FROM ihms_payment.t_payment
                WHERE added_datetime >= ? AND added_datetime < ?
                """, BigDecimal.class, from, to);

        List<Map<String, Object>> modeRows = jdbc.queryForList("""
                SELECT m.mode, COALESCE(SUM(m.amount), 0) AS amt
                FROM ihms_payment.t_payment_mode_detail m
                JOIN ihms_payment.t_payment p ON p.payment_id = m.payment_id
                WHERE p.added_datetime >= ? AND p.added_datetime < ?
                GROUP BY m.mode
                """, from, to);
        Map<String, BigDecimal> breakdown = new LinkedHashMap<>();
        for (Map<String, Object> r : modeRows) {
            int modeCode = r.get("mode") instanceof Number n ? n.intValue() : 1;
            BigDecimal amt = r.get("amt") instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(r.get("amt")));
            breakdown.put(MODE_NAMES.getOrDefault(modeCode, "MODE_" + modeCode), amt);
        }

        BigDecimal totalCreditNotes = jdbc.queryForObject("""
                SELECT COALESCE(SUM(amount), 0)
                FROM ihms_billing.t_credit_note
                WHERE added_datetime >= ? AND added_datetime < ?
                """, BigDecimal.class, from, to);

        BigDecimal totalDebitNotes = jdbc.queryForObject("""
                SELECT COALESCE(SUM(amount), 0)
                FROM ihms_billing.t_debit_note
                WHERE added_datetime >= ? AND added_datetime < ?
                """, BigDecimal.class, from, to);

        BigDecimal totalAmt = toBigDecimal(billRow.get("total_amount"));
        BigDecimal totalConc = toBigDecimal(billRow.get("total_concession"));
        BigDecimal cn = zeroIfNull(totalCreditNotes);
        BigDecimal dn = zeroIfNull(totalDebitNotes);
        BigDecimal netRevenue = totalAmt.subtract(totalConc).subtract(cn).add(dn);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("date", date.toString());
        out.put("cashierId", cashierId == null ? 0L : cashierId);
        out.put("totalBills", billRow.get("total_bills") instanceof Number n ? n.longValue() : 0L);
        out.put("totalAmount", totalAmt);
        out.put("totalPayments", zeroIfNull(totalPayments));
        out.put("paymentBreakdown", breakdown);
        out.put("totalConcession", totalConc);
        out.put("totalCreditNotes", cn);
        out.put("totalDebitNotes", dn);
        out.put("netRevenue", netRevenue);
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> analytics(String periodRaw, int days) {
        String period = normalizePeriod(periodRaw);
        int safeDays = Math.max(1, Math.min(days <= 0 ? 30 : days, 365));
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(safeDays);
        String truncUnit = switch (period) {
            case "WEEKLY" -> "week";
            case "MONTHLY" -> "month";
            default -> "day";
        };

        List<Map<String, Object>> billSeries = jdbc.queryForList("""
                SELECT TO_CHAR(DATE_TRUNC('%s', added_datetime), 'YYYY-MM-DD') AS bucket,
                       COALESCE(SUM(total_amount), 0) AS revenue,
                       COALESCE(SUM(balance_self + balance_non_self), 0) AS outstanding
                FROM ihms_billing.t_bill
                WHERE is_cancelled = FALSE
                  AND added_datetime >= ? AND added_datetime < ?
                GROUP BY 1
                ORDER BY 1 ASC
                """.formatted(truncUnit), Date.valueOf(from), Date.valueOf(to.plusDays(1)));

        List<Map<String, Object>> paySeries = jdbc.queryForList("""
                SELECT TO_CHAR(DATE_TRUNC('%s', added_datetime), 'YYYY-MM-DD') AS bucket,
                       COALESCE(SUM(amount), 0) AS collections
                FROM ihms_payment.t_payment
                WHERE added_datetime >= ? AND added_datetime < ?
                GROUP BY 1
                ORDER BY 1 ASC
                """.formatted(truncUnit), Date.valueOf(from), Date.valueOf(to.plusDays(1)));

        Map<String, BigDecimal> revByBucket = new LinkedHashMap<>();
        Map<String, BigDecimal> outByBucket = new LinkedHashMap<>();
        Map<String, BigDecimal> colByBucket = new LinkedHashMap<>();
        for (Map<String, Object> r : billSeries) {
            String b = String.valueOf(r.get("bucket"));
            revByBucket.put(b, toBigDecimal(r.get("revenue")));
            outByBucket.put(b, toBigDecimal(r.get("outstanding")));
        }
        for (Map<String, Object> r : paySeries) {
            String b = String.valueOf(r.get("bucket"));
            colByBucket.put(b, toBigDecimal(r.get("collections")));
        }

        List<String> labels = new ArrayList<>();
        revByBucket.keySet().forEach(labels::add);
        for (String b : colByBucket.keySet()) {
            if (!labels.contains(b)) labels.add(b);
        }
        labels.sort(String::compareTo);

        List<BigDecimal> revenue = new ArrayList<>();
        List<BigDecimal> outstanding = new ArrayList<>();
        List<BigDecimal> collections = new ArrayList<>();
        BigDecimal totalRev = BigDecimal.ZERO;
        BigDecimal totalOut = BigDecimal.ZERO;
        BigDecimal totalCol = BigDecimal.ZERO;
        for (String b : labels) {
            BigDecimal r = revByBucket.getOrDefault(b, BigDecimal.ZERO);
            BigDecimal o = outByBucket.getOrDefault(b, BigDecimal.ZERO);
            BigDecimal c = colByBucket.getOrDefault(b, BigDecimal.ZERO);
            revenue.add(r);
            outstanding.add(o);
            collections.add(c);
            totalRev = totalRev.add(r);
            totalOut = totalOut.add(o);
            totalCol = totalCol.add(c);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("period", period);
        out.put("labels", labels);
        out.put("revenue", revenue);
        out.put("outstanding", outstanding);
        out.put("collections", collections);
        out.put("totalRevenue", totalRev);
        out.put("totalOutstanding", totalOut);
        out.put("totalCollections", totalCol);
        return out;
    }

    private static String normalizeLedgerType(String eventType) {
        if (eventType == null) return "PAYMENT";
        return switch (eventType.toUpperCase(Locale.ROOT)) {
            case "REFUND" -> "REFUND";
            case "CREDIT_NOTE" -> "CREDIT_NOTE";
            case "DEBIT_NOTE" -> "DEBIT_NOTE";
            case "CONCESSION" -> "CONCESSION";
            default -> "PAYMENT";
        };
    }

    private static String normalizePeriod(String raw) {
        if (raw == null || raw.isBlank()) return "DAILY";
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "WEEKLY" -> "WEEKLY";
            case "MONTHLY" -> "MONTHLY";
            default -> "DAILY";
        };
    }

    private static LocalDate parseDateOrToday(String raw) {
        if (raw == null || raw.isBlank()) return LocalDate.now();
        try {
            return LocalDate.parse(raw.trim().substring(0, 10));
        } catch (DateTimeParseException | IndexOutOfBoundsException e) {
            throw new InvalidBillingRequestException("BILL_REQ_INVALID", "Invalid date (expected yyyy-MM-dd): " + raw);
        }
    }

    private static BigDecimal zeroIfNull(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static BigDecimal toBigDecimal(Object v) {
        if (v == null) return BigDecimal.ZERO;
        if (v instanceof BigDecimal b) return b;
        return new BigDecimal(String.valueOf(v));
    }
}
