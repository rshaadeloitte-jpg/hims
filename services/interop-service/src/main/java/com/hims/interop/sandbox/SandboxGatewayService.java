package com.hims.interop.sandbox;

import com.hims.interop.application.AbdmService;
import com.hims.interop.application.Hl7V2Parser;
import com.hims.interop.application.SmsService;
import com.hims.interop.application.WhatsappService;
import com.hims.interop.application.exceptions.InvalidRequestException;
import com.hims.interop.domain.model.AbdmRequestQueue;
import com.hims.interop.domain.model.SmsNotificationQueue;
import com.hims.interop.domain.model.WhatsappMessageQueue;
import com.hims.interop.domain.repository.AbdmRequestQueueRepository;
import com.hims.interop.domain.repository.SmsNotificationQueueRepository;
import com.hims.interop.domain.repository.WhatsappMessageQueueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Unified Dummy / Sandbox simulator for all external integrations in iHMS:
 *   1. UIDAI Aadhaar OTP / eKYC / Biometric
 *   2. Rajasthan Jan Aadhaar family &amp; beneficiary verification
 *   3. ABDM M0/M1/M2/M3 Gateway (Session, ABHA, HFR, HPR, HIP, HIU + queue callback simulation)
 *   4. eSanchar SMS Gateway (immediate + queued delivery simulation)
 *   5. WhatsApp Business Gateway (immediate + queued delivery/read simulation)
 *   6. NHCX / Chiranjeevi / RGHS / PM-JAY Payer Gateway
 *   7. PACS / DICOM (Orthanc / OHIF worklist &amp; viewer links)
 *   8. e-Raktkosh National Blood Bank Portal
 *   9. e-Aushadhi State Drug Warehouse (RMSCL)
 *  10. Payment Gateway (UPI / Razorpay / RajPay)
 *  11. LIS Analyzer HL7 v2 ORU^R01 simulator
 *
 * Deterministic responses keyed by input identifiers allow repeatable QA/demo testing
 * without live government or vendor credentials. OTP "000000" simulates an upstream failure;
 * any other 6-digit OTP (recommended: "123456") succeeds.
 */
@Service
public class SandboxGatewayService {

    private static final Logger log = LoggerFactory.getLogger(SandboxGatewayService.class);
    private static final int MAX_LOG_SIZE = 100;

    private static final String[] SAMPLE_FIRST_NAMES = {
            "Rajesh", "Sunita", "Mahendra", "Kavita", "Devendra", "Pooja", "Vikram", "Anita", "Ramesh", "Seema"
    };
    private static final String[] SAMPLE_LAST_NAMES = {
            "Sharma", "Rathore", "Meena", "Choudhary", "Agarwal", "Verma", "Joshi", "Prajapat", "Kumawat", "Saini"
    };
    private static final String[] SAMPLE_DISTRICTS = {
            "Jaipur", "Jodhpur", "Udaipur", "Kota", "Ajmer", "Bikaner", "Alwar", "Bhilwara", "Sikar", "Pali"
    };
    private static final String[] SAMPLE_PINCODES = {
            "302004", "342001", "313001", "324001", "305001", "334001", "301001", "311001", "332001", "306401"
    };

    private final boolean sandboxEnabled;
    private final AbdmService abdmService;
    private final SmsService smsService;
    private final WhatsappService whatsappService;
    private final AbdmRequestQueueRepository abdmRepo;
    private final SmsNotificationQueueRepository smsRepo;
    private final WhatsappMessageQueueRepository waRepo;

    private final Map<String, Map<String, Object>> uidaiTxnStore = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> paymentOrderStore = new ConcurrentHashMap<>();
    private final Deque<Map<String, Object>> sandboxLog = new ConcurrentLinkedDeque<>();

    @Autowired
    public SandboxGatewayService(
            @Value("${ihms.sandbox.enabled:true}") boolean sandboxEnabled,
            @Autowired(required = false) AbdmService abdmService,
            @Autowired(required = false) SmsService smsService,
            @Autowired(required = false) WhatsappService whatsappService,
            @Autowired(required = false) AbdmRequestQueueRepository abdmRepo,
            @Autowired(required = false) SmsNotificationQueueRepository smsRepo,
            @Autowired(required = false) WhatsappMessageQueueRepository waRepo) {
        this.sandboxEnabled = sandboxEnabled;
        this.abdmService = abdmService;
        this.smsService = smsService;
        this.whatsappService = whatsappService;
        this.abdmRepo = abdmRepo;
        this.smsRepo = smsRepo;
        this.waRepo = waRepo;
    }

    public SandboxGatewayService() {
        this(true, null, null, null, null, null, null);
    }

    public boolean isSandboxEnabled() {
        return sandboxEnabled;
    }

    // ------------------------------------------------------------------ status / catalog

    public Map<String, Object> status() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mode", sandboxEnabled ? "SANDBOX" : "LIVE");
        out.put("sandboxEnabled", sandboxEnabled);
        out.put("timestamp", Instant.now().toString());
        out.put("hints", Map.of(
                "defaultOtp", "123456",
                "failOtp", "000000",
                "sampleAadhaar", "234567890123",
                "sampleJanAadhaar", "JA2026RAJ001",
                "sampleAbhaNumber", "91-1234-5678-9012"
        ));
        out.put("integrations", List.of(
                integrationInfo("uidai-aadhaar", "UIDAI Aadhaar OTP & eKYC", "/api/v1/sandbox/uidai/otp", "ACTIVE"),
                integrationInfo("rajasthan-janaadhaar", "Rajasthan Jan Aadhaar", "/api/v1/sandbox/janaadhaar/verify", "ACTIVE"),
                integrationInfo("abdm-gateway", "ABDM M0/M1/M2/M3 (ABHA, HFR, HPR, HIP, HIU)", "/api/v1/sandbox/abdm/session", "ACTIVE"),
                integrationInfo("esanchar-sms", "eSanchar SMS Gateway", "/api/v1/sandbox/sms/send", "ACTIVE"),
                integrationInfo("whatsapp-business", "WhatsApp Business Notification API", "/api/v1/sandbox/whatsapp/send", "ACTIVE"),
                integrationInfo("nhcx-chiranjeevi", "NHCX / Chiranjeevi / RGHS / PM-JAY", "/api/v1/sandbox/nhcx/eligibility", "ACTIVE"),
                integrationInfo("pacs-dicom", "PACS / DICOM (Orthanc + OHIF)", "/api/v1/sandbox/pacs/worklist", "ACTIVE"),
                integrationInfo("eraktkosh", "e-Raktkosh National Blood Bank Portal", "/api/v1/sandbox/eraktkosh/availability", "ACTIVE"),
                integrationInfo("eaushadhi", "e-Aushadhi State Drug Warehouse (RMSCL)", "/api/v1/sandbox/eaushadhi/stock", "ACTIVE"),
                integrationInfo("payment-gateway", "UPI / Razorpay / RajPay Gateway", "/api/v1/sandbox/payments/initiate", "ACTIVE"),
                integrationInfo("lis-hl7", "LIS Analyzer HL7 v2 ORU^R01", "/api/v1/sandbox/lis/simulate-result", "ACTIVE"),
                integrationInfo("keycloak-sso", "Keycloak / RajSSO OIDC Provider", "/api/v1/auth/sso/providers", "ACTIVE")
        ));
        return out;
    }

    private Map<String, Object> integrationInfo(String code, String name, String sampleEndpoint, String status) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("name", name);
        m.put("mode", sandboxEnabled ? "SANDBOX_DUMMY" : "LIVE");
        m.put("status", status);
        m.put("sampleEndpoint", sampleEndpoint);
        return m;
    }

    // ------------------------------------------------------------------ 1. UIDAI Aadhaar

    public Map<String, Object> uidaiRequestOtp(String aadhaarNo) {
        String digits = cleanDigits(aadhaarNo);
        if (!digits.matches("^[2-9][0-9]{11}$")) {
            throw new InvalidRequestException("UIDAI_INVALID_AADHAAR",
                    "Aadhaar number must be 12 digits starting with 2-9");
        }
        String txnId = "UIDAI-SBX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
        String masked = "XXXX-XXXX-" + digits.substring(8);
        String mobileMasked = "XXXXXX" + digits.substring(8);
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("txnId", txnId);
        record.put("aadhaarNo", digits);
        record.put("maskedAadhaar", masked);
        record.put("mobileMasked", mobileMasked);
        record.put("dummyOtp", "123456");
        record.put("expiresAt", Instant.now().plusSeconds(300).toString());
        uidaiTxnStore.put(txnId, record);

        recordLog("UIDAI_OTP", masked, "OTP_SENT", Map.of("txnId", txnId, "dummyOtp", "123456"));

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("txnId", txnId);
        resp.put("maskedAadhaar", masked);
        resp.put("mobileMasked", mobileMasked);
        resp.put("dummyOtp", "123456");
        resp.put("status", "OTP_SENT");
        resp.put("expiresInSeconds", 300);
        return resp;
    }

    public Map<String, Object> uidaiVerifyEkyc(String txnId, String aadhaarNo, String otp) {
        if ("000000".equals(otp)) {
            throw new InvalidRequestException("UIDAI_OTP_MISMATCH", "Simulated UIDAI OTP verification failure (000000)");
        }
        if (otp == null || !otp.trim().matches("^[0-9]{6}$")) {
            throw new InvalidRequestException("UIDAI_INVALID_OTP", "OTP must be a 6-digit number (sandbox hint: 123456)");
        }
        String digits = cleanDigits(aadhaarNo);
        if (digits.isEmpty() && txnId != null && uidaiTxnStore.containsKey(txnId)) {
            digits = String.valueOf(uidaiTxnStore.get(txnId).get("aadhaarNo"));
        }
        if (!digits.matches("^[2-9][0-9]{11}$")) {
            digits = "234567890123";
        }

        int seed = Math.abs(digits.hashCode());
        String first = SAMPLE_FIRST_NAMES[seed % SAMPLE_FIRST_NAMES.length];
        String last = SAMPLE_LAST_NAMES[(seed / 7) % SAMPLE_LAST_NAMES.length];
        int dIdx = (seed / 13) % SAMPLE_DISTRICTS.length;
        String gender = (seed % 2 == 0) ? "M" : "F";
        int year = 1965 + (seed % 40);
        int month = 1 + (seed % 12);
        int day = 1 + (seed % 28);
        String dob = String.format("%04d-%02d-%02d", year, month, day);
        String masked = "XXXX-XXXX-" + digits.substring(8);

        String avatarSvg = "<svg xmlns='http://www.w3.org/2000/svg' width='96' height='96'>"
                + "<rect width='96' height='96' rx='12' fill='#1e3a5f'/>"
                + "<text x='50%' y='56%' text-anchor='middle' fill='#ffffff' font-size='32' font-family='sans-serif'>"
                + first.charAt(0) + last.charAt(0) + "</text></svg>";

        Map<String, Object> ekyc = new LinkedHashMap<>();
        ekyc.put("sandbox", true);
        ekyc.put("verified", true);
        ekyc.put("txnId", txnId != null && !txnId.isBlank() ? txnId : "UIDAI-SBX-" + UUID.randomUUID().toString().substring(0, 8));
        ekyc.put("authCode", "SBX-AUTH-" + digits.substring(6));
        ekyc.put("maskedAadhaar", masked);
        ekyc.put("fullName", first + " " + last);
        ekyc.put("gender", gender);
        ekyc.put("dob", dob);
        ekyc.put("careOf", (gender.equals("M") ? "S/O " : "W/O ") + "Mohan " + last);
        ekyc.put("mobile", "98290" + digits.substring(7));
        ekyc.put("address", Map.of(
                "house", String.valueOf(10 + (seed % 240)),
                "street", "Civil Lines, Sector " + (1 + (seed % 9)),
                "district", SAMPLE_DISTRICTS[dIdx],
                "state", "Rajasthan",
                "pincode", SAMPLE_PINCODES[dIdx],
                "country", "India"
        ));
        ekyc.put("photoBase64", "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(avatarSvg.getBytes(StandardCharsets.UTF_8)));
        ekyc.put("verifiedAt", Instant.now().toString());

        recordLog("UIDAI_EKYC", masked, "VERIFIED", Map.of("name", first + " " + last, "district", SAMPLE_DISTRICTS[dIdx]));
        return ekyc;
    }

    // ------------------------------------------------------------------ 2. Rajasthan Jan Aadhaar

    public Map<String, Object> verifyJanAadhaar(String janAadhaarId) {
        String id = (janAadhaarId == null || janAadhaarId.isBlank()) ? "JA2026RAJ001" : janAadhaarId.trim().toUpperCase(Locale.ROOT);
        int seed = Math.abs(id.hashCode());
        int dIdx = seed % SAMPLE_DISTRICTS.length;
        String last = SAMPLE_LAST_NAMES[seed % SAMPLE_LAST_NAMES.length];

        List<Map<String, Object>> members = List.of(
                Map.of("memberId", id + "-01", "name", "Sunita " + last, "relation", "HEAD", "gender", "F", "dob", "1982-04-12", "aadhaarMasked", "XXXX-XXXX-4412"),
                Map.of("memberId", id + "-02", "name", "Ramesh " + last, "relation", "SPOUSE", "gender", "M", "dob", "1979-08-21", "aadhaarMasked", "XXXX-XXXX-4413"),
                Map.of("memberId", id + "-03", "name", "Aarav " + last, "relation", "SON", "gender", "M", "dob", "2008-11-05", "aadhaarMasked", "XXXX-XXXX-4414")
        );

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("verified", true);
        resp.put("janAadhaarId", id);
        resp.put("hofName", "Sunita " + last);
        resp.put("category", (seed % 3 == 0) ? "BPL" : "NFSA");
        resp.put("chiranjeeviEligible", true);
        resp.put("rghsEligible", seed % 2 == 0);
        resp.put("sumInsuredInr", 2500000);
        resp.put("district", SAMPLE_DISTRICTS[dIdx]);
        resp.put("state", "Rajasthan");
        resp.put("bankAccountMasked", "XXXXXX" + String.format("%04d", 1000 + (seed % 8999)));
        resp.put("members", members);
        resp.put("verifiedAt", Instant.now().toString());

        recordLog("JAN_AADHAAR", id, "VERIFIED", Map.of("hofName", resp.get("hofName"), "members", members.size()));
        return resp;
    }

    // ------------------------------------------------------------------ 3. ABDM M0/M1/M2/M3

    public Map<String, Object> abdmSession() {
        String token = "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.sbx_" + UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("accessToken", token);
        resp.put("tokenType", "bearer");
        resp.put("expiresIn", 1200);
        resp.put("environment", "ABDM_SANDBOX_MOCK");
        resp.put("issuedAt", Instant.now().toString());
        recordLog("ABDM_SESSION", "GATEWAY", "TOKEN_ISSUED", Map.of("expiresIn", 1200));
        return resp;
    }

    public Map<String, Object> abdmHfrLookup(String facilityId) {
        String fid = (facilityId == null || facilityId.isBlank()) ? "IN0810000123" : facilityId.trim();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("facilityId", fid);
        resp.put("facilityName", "SMS Medical College & Attached Hospital, Jaipur");
        resp.put("facilityType", "Hospital - Tertiary Care");
        resp.put("ownership", "Government - State");
        resp.put("state", "Rajasthan");
        resp.put("district", "Jaipur");
        resp.put("hipActive", true);
        resp.put("hiuActive", true);
        resp.put("status", "ACTIVE");
        recordLog("ABDM_HFR", fid, "VERIFIED", Map.of("facilityName", resp.get("facilityName")));
        return resp;
    }

    public Map<String, Object> abdmHprLookup(String hprId) {
        String id = (hprId == null || hprId.isBlank()) ? "dr.arvind.sharma@hpr.abdm" : hprId.trim();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("hprId", id);
        resp.put("hprNumber", "44-5566-7788-9900");
        resp.put("name", "Dr. Arvind Sharma");
        resp.put("registrationNumber", "RMC-2011-48210");
        resp.put("council", "Rajasthan Medical Council");
        resp.put("specialty", "General Medicine");
        resp.put("verified", true);
        resp.put("status", "ACTIVE");
        recordLog("ABDM_HPR", id, "VERIFIED", Map.of("council", "Rajasthan Medical Council"));
        return resp;
    }

    public Map<String, Object> abdmSimulateMilestone(String milestone, Map<String, Object> payload) {
        String kind = switch (milestone == null ? "ABHA" : milestone.trim().toUpperCase(Locale.ROOT)) {
            case "M0", "HFR" -> AbdmRequestQueue.KIND_HFR;
            case "M1", "ABHA" -> AbdmRequestQueue.KIND_ABHA;
            case "M2", "HIP" -> AbdmRequestQueue.KIND_HIP;
            case "M3", "HIU" -> AbdmRequestQueue.KIND_HIU;
            default -> AbdmRequestQueue.KIND_CM;
        };
        String corrId = "SBX-" + kind + "-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
        Map<String, Object> cbPayload = buildSimulatedAbdmCallback(kind, corrId, payload);

        Long queueId = null;
        if (abdmService != null) {
            AbdmRequestQueue created = abdmService.create(kind, corrId, payload == null ? Map.of() : payload);
            AbdmRequestQueue done = abdmService.callback(corrId, cbPayload, AbdmRequestQueue.STATUS_COMPLETED);
            queueId = done.getId();
        }
        recordLog("ABDM_" + kind, corrId, "COMPLETED", cbPayload);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("queueId", queueId);
        resp.put("requestKind", kind);
        resp.put("milestone", AbdmRequestQueue.milestoneOf(kind));
        resp.put("correlationId", corrId);
        resp.put("status", "COMPLETED");
        resp.put("callback", cbPayload);
        return resp;
    }

    private Map<String, Object> buildSimulatedAbdmCallback(String kind, String corrId, Map<String, Object> req) {
        Map<String, Object> cb = new LinkedHashMap<>();
        cb.put("sandbox", true);
        cb.put("correlationId", corrId);
        cb.put("requestKind", kind);
        cb.put("acknowledgement", "ACCEPTED");
        cb.put("abdmTimestamp", Instant.now().toString());
        switch (kind) {
            case AbdmRequestQueue.KIND_ABHA -> {
                cb.put("abhaNumber", "91-" + String.format("%04d-%04d-%04d", 1000 + Math.abs(corrId.hashCode() % 8999), 2045, 7890));
                cb.put("abhaAddress", "patient." + Math.abs(corrId.hashCode() % 9999) + "@sbx");
                cb.put("kycVerified", true);
            }
            case AbdmRequestQueue.KIND_HIP -> {
                cb.put("careContextLinked", true);
                cb.put("careContextRef", "CC-" + corrId.substring(Math.max(0, corrId.length() - 8)));
            }
            case AbdmRequestQueue.KIND_HIU -> {
                cb.put("consentArtefactId", "CA-" + UUID.randomUUID().toString().substring(0, 12));
                cb.put("hiTypes", List.of("OPConsultation", "DiagnosticReport", "Prescription", "DischargeSummary"));
                cb.put("status", "GRANTED");
            }
            case AbdmRequestQueue.KIND_HFR -> {
                cb.put("facilityId", "IN0810000123");
                cb.put("verified", true);
            }
            default -> cb.put("consentStatus", "GRANTED");
        }
        return cb;
    }

    // ------------------------------------------------------------------ 4 & 5. SMS & WhatsApp

    public Map<String, Object> sendDummySms(String recipient, String template, Map<String, Object> vars) {
        String to = (recipient == null || recipient.isBlank()) ? "9829012345" : recipient.trim();
        String tpl = (template == null || template.isBlank()) ? "IHMS_GENERIC_SMS" : template.trim();
        String providerId = "ESANCHAR-SBX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        Long messageId = null;
        if (smsService != null) {
            SmsNotificationQueue q = smsService.create(tpl, to, SmsNotificationQueue.GATEWAY_ESANCHAR, vars);
            smsService.applyStatus(q.getId(), SmsNotificationQueue.STATUS_SENT, providerId, "Sandbox dispatched");
            smsService.applyStatus(q.getId(), SmsNotificationQueue.STATUS_DELIVERED, providerId, "Sandbox delivered");
            messageId = q.getId();
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("gateway", "eSanchar-SANDBOX");
        resp.put("messageId", messageId);
        resp.put("providerMessageId", providerId);
        resp.put("recipient", to);
        resp.put("template", tpl);
        resp.put("vars", vars == null ? Map.of() : vars);
        resp.put("status", "DELIVERED");
        resp.put("deliveredAt", Instant.now().toString());
        recordLog("SMS_ESANCHAR", to, "DELIVERED", resp);
        return resp;
    }

    public Map<String, Object> sendDummyWhatsapp(String recipient, String template, Map<String, Object> vars) {
        String to = (recipient == null || recipient.isBlank()) ? "+919829012345" : recipient.trim();
        String tpl = (template == null || template.isBlank()) ? "IHMS_APPT_CONFIRM" : template.trim();
        String providerId = "WA-SBX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        Long messageId = null;
        if (whatsappService != null) {
            WhatsappMessageQueue q = whatsappService.create(tpl, to, vars);
            whatsappService.applyStatus(q.getId(), WhatsappMessageQueue.STATUS_SENT, providerId, "Sandbox sent");
            whatsappService.applyStatus(q.getId(), WhatsappMessageQueue.STATUS_DELIVERED, providerId, "Sandbox delivered");
            messageId = q.getId();
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("gateway", "WhatsApp-Business-SANDBOX");
        resp.put("messageId", messageId);
        resp.put("providerMessageId", providerId);
        resp.put("recipient", to);
        resp.put("template", tpl);
        resp.put("vars", vars == null ? Map.of() : vars);
        resp.put("status", "DELIVERED");
        resp.put("deliveredAt", Instant.now().toString());
        recordLog("WHATSAPP", to, "DELIVERED", resp);
        return resp;
    }

    // ------------------------------------------------------------------ 6. NHCX / Chiranjeevi / RGHS

    public Map<String, Object> nhcxEligibility(String schemeCode, String beneficiaryId, Long patientId) {
        String scheme = (schemeCode == null || schemeCode.isBlank()) ? "CHIRANJEEVI" : schemeCode.trim().toUpperCase(Locale.ROOT);
        String ben = (beneficiaryId == null || beneficiaryId.isBlank()) ? "JA2026RAJ001" : beneficiaryId.trim();
        BigDecimal balance = switch (scheme) {
            case "PMJAY", "AB-PMJAY" -> new BigDecimal("500000.00");
            case "RGHS" -> new BigDecimal("1000000.00");
            default -> new BigDecimal("2500000.00");
        };
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("correlationId", "NHCX-ELIG-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT));
        resp.put("schemeCode", scheme);
        resp.put("beneficiaryId", ben);
        resp.put("patientId", patientId);
        resp.put("eligible", true);
        resp.put("policyStatus", "ACTIVE");
        resp.put("availableBalanceInr", balance);
        resp.put("copayPercent", 0);
        resp.put("validUntil", LocalDate.now().plusYears(1).toString());
        resp.put("checkedAt", Instant.now().toString());
        recordLog("NHCX_ELIGIBILITY", ben, "ELIGIBLE", Map.of("scheme", scheme, "balance", balance));
        return resp;
    }

    public Map<String, Object> nhcxPreAuth(String schemeCode, String packageCode, BigDecimal requestedAmount, String beneficiaryId) {
        BigDecimal amount = (requestedAmount == null || requestedAmount.compareTo(BigDecimal.ZERO) <= 0)
                ? new BigDecimal("45000.00") : requestedAmount;
        String approvalNo = "SBX-PA-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("approvalNo", approvalNo);
        resp.put("schemeCode", schemeCode == null || schemeCode.isBlank() ? "CHIRANJEEVI" : schemeCode);
        resp.put("packageCode", packageCode == null || packageCode.isBlank() ? "PKG-SURG-001" : packageCode);
        resp.put("beneficiaryId", beneficiaryId == null || beneficiaryId.isBlank() ? "JA2026RAJ001" : beneficiaryId);
        resp.put("requestedAmount", amount);
        resp.put("approvedAmount", amount);
        resp.put("status", "APPROVED");
        resp.put("remarks", "Sandbox auto-approved under Maa/Chiranjeevi Health Insurance");
        resp.put("approvedAt", Instant.now().toString());
        recordLog("NHCX_PREAUTH", approvalNo, "APPROVED", Map.of("amount", amount));
        return resp;
    }

    public Map<String, Object> nhcxClaimSettle(String claimRef, BigDecimal claimAmount) {
        BigDecimal amount = (claimAmount == null || claimAmount.compareTo(BigDecimal.ZERO) <= 0)
                ? new BigDecimal("45000.00") : claimAmount;
        String utr = "SBXUTR" + System.currentTimeMillis();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("claimRef", claimRef == null || claimRef.isBlank() ? "CLM-SBX-001" : claimRef);
        resp.put("claimedAmount", amount);
        resp.put("settledAmount", amount);
        resp.put("utrNumber", utr);
        resp.put("status", "SETTLED");
        resp.put("settledAt", Instant.now().toString());
        recordLog("NHCX_CLAIM", String.valueOf(resp.get("claimRef")), "SETTLED", Map.of("utr", utr, "amount", amount));
        return resp;
    }

    // ------------------------------------------------------------------ 7. PACS / DICOM

    public Map<String, Object> pacsWorklist(String modality) {
        String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        List<Map<String, Object>> all = List.of(
                pacsItem("ACC-" + today + "-001", "CR", "Chest X-Ray PA View", "1.2.826.0.1.3680043.8.498.1001"),
                pacsItem("ACC-" + today + "-002", "CT", "NCCT Head (Brain)", "1.2.826.0.1.3680043.8.498.1002"),
                pacsItem("ACC-" + today + "-003", "MR", "MRI Lumbar Spine", "1.2.826.0.1.3680043.8.498.1003"),
                pacsItem("ACC-" + today + "-004", "US", "USG Whole Abdomen", "1.2.826.0.1.3680043.8.498.1004")
        );
        List<Map<String, Object>> filtered = (modality == null || modality.isBlank())
                ? all
                : all.stream().filter(i -> modality.equalsIgnoreCase(String.valueOf(i.get("modality")))).toList();
        return Map.of(
                "sandbox", true,
                "pacsServer", "orthanc-sandbox.ihms.local:8042",
                "aeTitle", "IHMS_PACS_SBX",
                "count", filtered.size(),
                "worklist", filtered
        );
    }

    public Map<String, Object> pacsViewerMetadata(String accessionNo) {
        String acc = (accessionNo == null || accessionNo.isBlank()) ? "ACC-SBX-001" : accessionNo.trim();
        String studyUid = "1.2.826.0.1.3680043.8.498." + Math.abs(acc.hashCode() % 900000 + 100000);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("accessionNo", acc);
        resp.put("studyInstanceUid", studyUid);
        resp.put("orthancStudyId", "sbx-study-" + Math.abs(acc.hashCode() % 10000));
        resp.put("viewerUrl", "/api/v1/sandbox/pacs/studies/" + acc + "/viewer");
        resp.put("dicomWebWadoRsUrl", "http://orthanc-sandbox.ihms.local:8042/dicom-web/studies/" + studyUid);
        resp.put("seriesCount", 2);
        resp.put("instanceCount", 48);
        resp.put("modality", acc.contains("CT") ? "CT" : acc.contains("MR") ? "MR" : "CR");
        resp.put("status", "AVAILABLE");
        recordLog("PACS_VIEWER", acc, "STUDY_READY", Map.of("studyUid", studyUid));
        return resp;
    }

    private Map<String, Object> pacsItem(String acc, String modality, String desc, String studyUid) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("accessionNo", acc);
        m.put("modality", modality);
        m.put("studyDescription", desc);
        m.put("studyInstanceUid", studyUid);
        m.put("aeTitle", "IHMS_" + modality + "_01");
        m.put("status", "SCHEDULED");
        return m;
    }

    // ------------------------------------------------------------------ 8. e-Raktkosh

    public Map<String, Object> eraktkoshAvailability(String bloodGroup, String district) {
        String dist = (district == null || district.isBlank()) ? "Jaipur" : district.trim();
        String bg = (bloodGroup == null || bloodGroup.isBlank()) ? null : bloodGroup.trim().toUpperCase(Locale.ROOT);

        List<Map<String, Object>> centers = List.of(
                eraktCenter("RJ-JAI-001", "SMS Hospital Blood Centre, Jaipur", dist, Map.of("O+", 34, "A+", 22, "B+", 28, "AB+", 12, "O-", 6, "A-", 4, "B-", 5, "AB-", 2)),
                eraktCenter("RJ-JAI-002", "Ruhs / Jaipuria Hospital Blood Bank, Jaipur", dist, Map.of("O+", 18, "A+", 14, "B+", 19, "AB+", 7, "O-", 3, "A-", 2, "B-", 3, "AB-", 1)),
                eraktCenter("RJ-JAI-003", "Mahila Chikitsalaya Blood Bank, Sanganeri Gate", dist, Map.of("O+", 15, "A+", 11, "B+", 16, "AB+", 5, "O-", 4, "A-", 2, "B-", 2, "AB-", 1))
        );
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("portal", "e-Raktkosh SANDBOX");
        resp.put("district", dist);
        resp.put("bloodGroupFilter", bg);
        resp.put("bloodBanks", centers);
        resp.put("syncedAt", Instant.now().toString());
        return resp;
    }

    private Map<String, Object> eraktCenter(String code, String name, String district, Map<String, Integer> units) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("centerCode", code);
        m.put("name", name);
        m.put("district", district);
        m.put("category", "Government");
        m.put("availableUnits", units);
        return m;
    }

    // ------------------------------------------------------------------ 9. e-Aushadhi (RMSCL)

    public Map<String, Object> eaushadhiStock(String query) {
        List<Map<String, Object>> catalog = List.of(
                Map.of("edlCode", "EDL-001", "drugName", "Paracetamol 500 mg Tablet", "strength", "500 mg", "form", "Tablet", "warehouseStock", 45000, "batchNo", "RMSCL26A01", "expiry", "2028-06-30"),
                Map.of("edlCode", "EDL-014", "drugName", "Amoxicillin + Clavulanic Acid 625 mg", "strength", "625 mg", "form", "Tablet", "warehouseStock", 18500, "batchNo", "RMSCL26B12", "expiry", "2028-03-31"),
                Map.of("edlCode", "EDL-029", "drugName", "Ceftriaxone 1 g Injection", "strength", "1 g", "form", "Vial", "warehouseStock", 9200, "batchNo", "RMSCL26C07", "expiry", "2027-12-31"),
                Map.of("edlCode", "EDL-042", "drugName", "Pantoprazole 40 mg Injection", "strength", "40 mg", "form", "Vial", "warehouseStock", 12400, "batchNo", "RMSCL26D19", "expiry", "2028-01-31"),
                Map.of("edlCode", "EDL-088", "drugName", "Normal Saline 0.9% 500 mL IV", "strength", "0.9%", "form", "Bottle", "warehouseStock", 32000, "batchNo", "RMSCL26E04", "expiry", "2028-09-30"),
                Map.of("edlCode", "EDL-105", "drugName", "Metformin 500 mg SR Tablet", "strength", "500 mg", "form", "Tablet", "warehouseStock", 60000, "batchNo", "RMSCL26F22", "expiry", "2028-11-30")
        );
        List<Map<String, Object>> filtered = (query == null || query.isBlank())
                ? catalog
                : catalog.stream().filter(d -> String.valueOf(d.get("drugName")).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
                        || String.valueOf(d.get("edlCode")).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
        return Map.of(
                "sandbox", true,
                "warehouse", "RMSCL District Drug Warehouse, Jaipur",
                "count", filtered.size(),
                "items", filtered,
                "fetchedAt", Instant.now().toString()
        );
    }

    // ------------------------------------------------------------------ 10. Payment Gateway (UPI / RajPay)

    public Map<String, Object> initiatePayment(BigDecimal amount, String billNo, String mode) {
        BigDecimal amt = (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) ? new BigDecimal("500.00") : amount;
        String orderId = "PAY-SBX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        String ref = (billNo == null || billNo.isBlank()) ? "BILL-SBX-001" : billNo.trim();
        String payMode = (mode == null || mode.isBlank()) ? "UPI" : mode.trim().toUpperCase(Locale.ROOT);

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("sandbox", true);
        order.put("gateway", "RajPay/UPI-SANDBOX");
        order.put("orderId", orderId);
        order.put("billNo", ref);
        order.put("amountInr", amt);
        order.put("mode", payMode);
        order.put("upiIntentUri", "upi://pay?pa=ihms.hospital@sbx&pn=iHMS+Hospital&tr=" + orderId + "&am=" + amt + "&cu=INR");
        order.put("status", "INITIATED");
        order.put("createdAt", Instant.now().toString());
        paymentOrderStore.put(orderId, order);
        recordLog("PAYMENT_INIT", orderId, "INITIATED", Map.of("billNo", ref, "amount", amt, "mode", payMode));
        return order;
    }

    public Map<String, Object> verifyPayment(String orderId, boolean simulateFailure) {
        if (orderId == null || orderId.isBlank()) {
            throw new InvalidRequestException("BEXA003", "orderId is required");
        }
        Map<String, Object> existing = paymentOrderStore.getOrDefault(orderId, new LinkedHashMap<>());
        Map<String, Object> resp = new LinkedHashMap<>(existing);
        resp.put("sandbox", true);
        resp.put("orderId", orderId);
        resp.put("status", simulateFailure ? "FAILED" : "CAPTURED");
        resp.put("utrNumber", simulateFailure ? null : "UPI" + System.currentTimeMillis());
        resp.put("verifiedAt", Instant.now().toString());
        paymentOrderStore.put(orderId, resp);
        recordLog("PAYMENT_VERIFY", orderId, String.valueOf(resp.get("status")), resp);
        return resp;
    }

    // ------------------------------------------------------------------ 11. LIS Analyzer HL7 v2 simulator

    public Map<String, Object> simulateLisResult(String patientId, String sampleBarcode, String panel) {
        String pid = (patientId == null || patientId.isBlank()) ? "1001" : patientId.trim();
        String barcode = (sampleBarcode == null || sampleBarcode.isBlank()) ? "SMP-" + System.currentTimeMillis() % 100000 : sampleBarcode.trim();
        String testPanel = (panel == null || panel.isBlank()) ? "CBC" : panel.trim().toUpperCase(Locale.ROOT);
        String ts = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "120000";

        String hl7 = switch (testPanel) {
            case "LFT" -> "MSH|^~\\&|MINDRAY_BS480|IHMS_LAB|IHMS|HOSP|" + ts + "|||ORU^R01|MSG" + barcode + "|P|2.5\r"
                    + "PID|1||" + pid + "||SHARMA^RAJESH||19850512|M\r"
                    + "OBR|1|" + barcode + "|" + barcode + "|LFT^Liver Function Test|||" + ts + "\r"
                    + "OBX|1|NM|TBIL^Total Bilirubin||0.9|mg/dL|0.2-1.2|N|||F\r"
                    + "OBX|2|NM|ALT^SGPT (ALT)||34|U/L|7-56|N|||F\r"
                    + "OBX|3|NM|AST^SGOT (AST)||28|U/L|10-40|N|||F";
            case "KFT" -> "MSH|^~\\&|MINDRAY_BS480|IHMS_LAB|IHMS|HOSP|" + ts + "|||ORU^R01|MSG" + barcode + "|P|2.5\r"
                    + "PID|1||" + pid + "||SHARMA^RAJESH||19850512|M\r"
                    + "OBR|1|" + barcode + "|" + barcode + "|KFT^Kidney Function Test|||" + ts + "\r"
                    + "OBX|1|NM|UREA^Blood Urea||28|mg/dL|15-40|N|||F\r"
                    + "OBX|2|NM|CREAT^Serum Creatinine||0.95|mg/dL|0.6-1.3|N|||F\r"
                    + "OBX|3|NM|NA^Sodium||139|mEq/L|136-145|N|||F";
            default -> "MSH|^~\\&|SYSMEX_XN550|IHMS_LAB|IHMS|HOSP|" + ts + "|||ORU^R01|MSG" + barcode + "|P|2.5\r"
                    + "PID|1||" + pid + "||SHARMA^RAJESH||19850512|M\r"
                    + "OBR|1|" + barcode + "|" + barcode + "|CBC^Complete Blood Count|||" + ts + "\r"
                    + "OBX|1|NM|HGB^Hemoglobin||13.8|g/dL|12.0-16.0|N|||F\r"
                    + "OBX|2|NM|WBC^Total WBC Count||7.4|10^3/uL|4.0-11.0|N|||F\r"
                    + "OBX|3|NM|PLT^Platelet Count||245|10^3/uL|150-450|N|||F";
        };

        Hl7V2Parser.Hl7Message parsedMsg = Hl7V2Parser.parse(hl7);
        Map<String, Object> parsed = Map.of(
                "messageType", parsedMsg.fullType(),
                "controlId", parsedMsg.controlId(),
                "sendingApp", parsedMsg.sendingApp(),
                "pid", parsedMsg.pid(),
                "obr", parsedMsg.obr(),
                "obx", parsedMsg.obx()
        );
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("sandbox", true);
        resp.put("analyzer", testPanel.equals("CBC") ? "Sysmex XN-550 (Sandbox)" : "Mindray BS-480 (Sandbox)");
        resp.put("panel", testPanel);
        resp.put("sampleBarcode", barcode);
        resp.put("rawHl7", hl7);
        resp.put("parsed", parsed);
        resp.put("generatedAt", Instant.now().toString());
        recordLog("LIS_HL7", barcode, "RESULT_GENERATED", Map.of("panel", testPanel, "patientId", pid));
        return resp;
    }

    // ------------------------------------------------------------------ Auto-dispatch pending queues

    public Map<String, Object> dispatchPendingQueues() {
        int abdmProcessed = 0;
        int smsProcessed = 0;
        int waProcessed = 0;

        if (abdmRepo != null && abdmService != null) {
            List<AbdmRequestQueue> pending = abdmRepo.findByStatusOrderByIdAsc(AbdmRequestQueue.STATUS_ACCEPTED);
            for (AbdmRequestQueue row : pending) {
                if (!row.hasCallback()) {
                    Map<String, Object> cb = buildSimulatedAbdmCallback(row.getRequestKind(), row.getCorrelationId(), Map.of());
                    abdmService.callback(row.getCorrelationId(), cb, AbdmRequestQueue.STATUS_COMPLETED);
                    abdmProcessed++;
                }
            }
        }
        if (smsRepo != null && smsService != null) {
            List<SmsNotificationQueue> queued = smsRepo.findByStatusOrderByIdDesc(SmsNotificationQueue.STATUS_QUEUED);
            for (SmsNotificationQueue msg : queued) {
                String pid = "ESANCHAR-SBX-" + msg.getId();
                smsService.applyStatus(msg.getId(), SmsNotificationQueue.STATUS_SENT, pid, "Sandbox auto-dispatched");
                smsService.applyStatus(msg.getId(), SmsNotificationQueue.STATUS_DELIVERED, pid, "Sandbox auto-delivered");
                smsProcessed++;
            }
        }
        if (waRepo != null && whatsappService != null) {
            List<WhatsappMessageQueue> queued = waRepo.findByStatusOrderByIdDesc(WhatsappMessageQueue.STATUS_QUEUED);
            for (WhatsappMessageQueue msg : queued) {
                String pid = "WA-SBX-" + msg.getId();
                whatsappService.applyStatus(msg.getId(), WhatsappMessageQueue.STATUS_SENT, pid, "Sandbox auto-dispatched");
                whatsappService.applyStatus(msg.getId(), WhatsappMessageQueue.STATUS_DELIVERED, pid, "Sandbox auto-delivered");
                waProcessed++;
            }
        }
        if (abdmProcessed + smsProcessed + waProcessed > 0) {
            log.info("Sandbox auto-dispatch completed: abdm={}, sms={}, whatsapp={}", abdmProcessed, smsProcessed, waProcessed);
        }
        return Map.of(
                "sandbox", true,
                "abdmDispatched", abdmProcessed,
                "smsDispatched", smsProcessed,
                "whatsappDispatched", waProcessed,
                "ranAt", Instant.now().toString()
        );
    }

    public List<Map<String, Object>> recentLogs() {
        return new ArrayList<>(sandboxLog);
    }

    // ------------------------------------------------------------------ helpers

    private void recordLog(String integration, String target, String status, Map<String, Object> detail) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", UUID.randomUUID().toString().substring(0, 8));
        entry.put("timestamp", Instant.now().toString());
        entry.put("integration", integration);
        entry.put("target", target);
        entry.put("status", status);
        entry.put("detail", detail);
        sandboxLog.addFirst(entry);
        while (sandboxLog.size() > MAX_LOG_SIZE) {
            sandboxLog.pollLast();
        }
    }

    private static String cleanDigits(String raw) {
        return raw == null ? "" : raw.replaceAll("[^0-9]", "");
    }
}
