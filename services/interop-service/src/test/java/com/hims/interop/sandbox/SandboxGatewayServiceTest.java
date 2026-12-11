package com.hims.interop.sandbox;

import com.hims.interop.application.exceptions.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SandboxGatewayServiceTest {

    private final SandboxGatewayService service = new SandboxGatewayService();

    @Test
    void statusListsAllExternalIntegrations() {
        Map<String, Object> status = service.status();
        assertThat(status.get("mode")).isEqualTo("SANDBOX");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> integrations = (List<Map<String, Object>>) status.get("integrations");
        assertThat(integrations).hasSizeGreaterThanOrEqualTo(12);
    }

    @Test
    void uidaiOtpAndEkycWorkDeterministicallyAndRejectFailOtp() {
        Map<String, Object> otp = service.uidaiRequestOtp("234567890123");
        assertThat(otp.get("dummyOtp")).isEqualTo("123456");
        assertThat(otp.get("maskedAadhaar")).isEqualTo("XXXX-XXXX-0123");

        Map<String, Object> ekyc = service.uidaiVerifyEkyc(String.valueOf(otp.get("txnId")), null, "123456");
        assertThat(ekyc.get("verified")).isEqualTo(true);
        assertThat(ekyc.get("fullName")).asString().isNotBlank();
        assertThat(ekyc.get("photoBase64")).asString().startsWith("data:image/svg+xml;base64,");

        assertThatThrownBy(() -> service.uidaiVerifyEkyc(String.valueOf(otp.get("txnId")), "234567890123", "000000"))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void janAadhaarAbdmNhcxPacsEraktkoshEaushadhiPaymentAndLisSimulateEndToEnd() {
        Map<String, Object> ja = service.verifyJanAadhaar("JA2026RAJ001");
        assertThat(ja.get("verified")).isEqualTo(true);
        assertThat(ja.get("chiranjeeviEligible")).isEqualTo(true);

        Map<String, Object> abdm = service.abdmSimulateMilestone("M2", Map.of("patientId", 101));
        assertThat(abdm.get("milestone")).isEqualTo("M2");
        assertThat(abdm.get("status")).isEqualTo("COMPLETED");

        Map<String, Object> elig = service.nhcxEligibility("CHIRANJEEVI", "JA2026RAJ001", 101L);
        assertThat(elig.get("eligible")).isEqualTo(true);
        assertThat(elig.get("availableBalanceInr")).isEqualTo(new BigDecimal("2500000.00"));

        Map<String, Object> preauth = service.nhcxPreAuth("CHIRANJEEVI", "PKG-001", new BigDecimal("35000"), "JA2026RAJ001");
        assertThat(preauth.get("status")).isEqualTo("APPROVED");

        Map<String, Object> pacs = service.pacsWorklist("CT");
        assertThat(pacs.get("count")).isEqualTo(1);

        Map<String, Object> blood = service.eraktkoshAvailability("O+", "Jaipur");
        assertThat(blood.get("portal")).isEqualTo("e-Raktkosh SANDBOX");

        Map<String, Object> drug = service.eaushadhiStock("Paracetamol");
        assertThat(drug.get("count")).isEqualTo(1);

        Map<String, Object> payInit = service.initiatePayment(new BigDecimal("750.00"), "BILL-1", "UPI");
        Map<String, Object> payVerify = service.verifyPayment(String.valueOf(payInit.get("orderId")), false);
        assertThat(payVerify.get("status")).isEqualTo("CAPTURED");
        assertThat(payVerify.get("utrNumber")).asString().startsWith("UPI");

        Map<String, Object> lis = service.simulateLisResult("1001", "SMP-99", "CBC");
        assertThat(lis.get("rawHl7")).asString().contains("OBX|1|NM|HGB^Hemoglobin");
        assertThat(service.recentLogs()).isNotEmpty();
    }
}
