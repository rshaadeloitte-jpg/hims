package com.hims.billing.application;

import com.hims.billing.domain.model.Bill;
import com.hims.billing.domain.model.BillPaymentLedger;
import com.hims.billing.domain.repository.DebitNoteRepository;
import com.hims.payments.application.PaymentService;
import com.hims.payments.domain.model.Payment;
import com.hims.payments.domain.model.PaymentModeDetail;
import com.hims.payments.domain.repository.PaymentModeDetailRepository;
import com.hims.payments.domain.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BillingAnalyticsServiceTest {

    @Mock private BillingService billingService;
    @Mock private BillPaymentLedgerService ledgerService;
    @Mock private DebitNoteRepository debitNoteRepository;
    @Mock private PaymentService paymentService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private PaymentModeDetailRepository modeRepository;
    @Mock private JdbcTemplate jdbc;

    private BillingAnalyticsService service;

    @BeforeEach
    void setUp() {
        service = new BillingAnalyticsService(
                billingService, ledgerService, debitNoteRepository,
                paymentService, paymentRepository, modeRepository, jdbc);
    }

    @Test
    void paymentReceipt_buildsReceiptWithMode() {
        Payment p = new Payment();
        p.setPaymentId(42L); p.setBillId(7L); p.setAmount(new BigDecimal("1250.00"));
        p.setAddedDatetime(Timestamp.from(Instant.now()));
        PaymentModeDetail md = new PaymentModeDetail();
        md.setMode((short) 4); md.setAmount(new BigDecimal("1250.00"));

        when(paymentRepository.findById(42L)).thenReturn(Optional.of(p));
        when(modeRepository.findByPaymentIdOrderByModeDetailIdAsc(42L)).thenReturn(List.of(md));

        Map<String, Object> rcpt = service.paymentReceipt(42L);
        assertThat(rcpt.get("receiptNo")).isEqualTo("RCPT-000042");
        assertThat(rcpt.get("paymentMethod")).isEqualTo("UPI");
        assertThat(rcpt.get("amount")).isEqualTo(new BigDecimal("1250.00"));
    }

    @Test
    void applyAdvance_delegatesToPaymentService() {
        Bill b = new Bill();
        b.setBillId(9L); b.setPatientId(33L);
        when(billingService.get(9L)).thenReturn(b);

        service.applyAdvanceToBill(9L, new BigDecimal("500.00"));
        verify(paymentService).pay(9L, 33L, new BigDecimal("500.00"), List.of(), true);
    }

    @Test
    void billLedger_combinesLedgerAndNotes() {
        Bill b = new Bill(); b.setBillId(5L);
        b.setBalanceSelf(new BigDecimal("200.00")); b.setBalanceNonSelf(BigDecimal.ZERO);
        BillPaymentLedger row = new BillPaymentLedger();
        row.setLedgerId(1L); row.setBillId(5L); row.setEventType("PAYMENT");
        row.setPaidSelf(new BigDecimal("300.00")); row.setPaidNonSelf(BigDecimal.ZERO);
        row.setBalanceSelf(new BigDecimal("200.00")); row.setBalanceNonSelf(BigDecimal.ZERO);

        when(billingService.get(5L)).thenReturn(b);
        when(ledgerService.listForBill(5L)).thenReturn(List.of(row));
        when(billingService.creditNotesForBill(5L)).thenReturn(List.of());
        when(debitNoteRepository.findByBillId(5L)).thenReturn(List.of());

        List<Map<String, Object>> out = service.billLedger(5L);
        assertThat(out).hasSize(1);
        assertThat(out.get(0).get("entryType")).isEqualTo("PAYMENT");
        assertThat(out.get(0).get("amount")).isEqualTo(new BigDecimal("300.00"));
    }

    @Test
    void dayCloseSummary_aggregatesTotals() {
        when(jdbc.queryForMap(anyString(), any(Timestamp.class), any(Timestamp.class))).thenReturn(Map.of(
                "total_bills", 4L,
                "total_amount", new BigDecimal("4000.00"),
                "total_concession", new BigDecimal("200.00")
        ));
        when(jdbc.queryForObject(anyString(), eq(BigDecimal.class), any(Timestamp.class), any(Timestamp.class)))
                .thenReturn(new BigDecimal("3500.00"))
                .thenReturn(new BigDecimal("100.00"))
                .thenReturn(new BigDecimal("50.00"));
        when(jdbc.queryForList(anyString(), any(Timestamp.class), any(Timestamp.class))).thenReturn(List.of(
                Map.of("mode", 1, "amt", new BigDecimal("3500.00"))
        ));

        Map<String, Object> summary = service.dayCloseSummary("2026-12-11", 10L);
        assertThat(summary.get("totalBills")).isEqualTo(4L);
        assertThat(summary.get("netRevenue")).isEqualTo(new BigDecimal("3750.00"));
    }
}
