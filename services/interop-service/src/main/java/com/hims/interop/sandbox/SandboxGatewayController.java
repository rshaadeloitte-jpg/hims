package com.hims.interop.sandbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * REST endpoints for all dummy/sandbox external integrations in iHMS.
 * Exposed under both /api/v1/sandbox/* and /api/v1/integrations/sandbox/*.
 */
@RestController
@RequestMapping({"/api/v1/sandbox", "/api/v1/integrations/sandbox"})
@Tag(name = "External Integrations Sandbox", description = "Dummy/sandbox simulators for UIDAI Aadhaar, Jan Aadhaar, ABDM M0-M3, eSanchar SMS, WhatsApp, NHCX/Chiranjeevi, PACS/DICOM, e-Raktkosh, e-Aushadhi, UPI Payment Gateway, and LIS HL7")
public class SandboxGatewayController {

    private final SandboxGatewayService service;
    private final ObjectMapper objectMapper;

    public SandboxGatewayController(SandboxGatewayService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/status")
    @Operation(summary = "List all configured dummy external integrations and test hints")
    public Map<String, Object> status() {
        return service.status();
    }

    @GetMapping("/notifications/log")
    @Operation(summary = "Inspect recent dummy external integration calls and dispatched OTP/SMS/WhatsApp messages")
    public List<Map<String, Object>> logs() {
        return service.recentLogs();
    }

    @PostMapping("/dispatch-pending")
    @Operation(summary = "Immediately simulate upstream callbacks/delivery for all pending ABDM, SMS, and WhatsApp queue rows")
    public Map<String, Object> dispatchPending() {
        return service.dispatchPendingQueues();
    }

    // ---- UIDAI Aadhaar ----

    @PostMapping("/uidai/otp")
    @Operation(summary = "Simulate UIDAI Aadhaar OTP generation (returns dummyOtp 123456)")
    public Map<String, Object> uidaiOtp(@RequestBody JsonNode body) {
        return service.uidaiRequestOtp(body == null ? null : body.path("aadhaarNo").asText(null));
    }

    @PostMapping("/uidai/ekyc")
    @Operation(summary = "Simulate UIDAI Aadhaar eKYC demographic & photo verification (use OTP 123456; 000000 fails)")
    public Map<String, Object> uidaiEkyc(@RequestBody JsonNode body) {
        String txnId = body == null ? null : body.path("txnId").asText(null);
        String aadhaarNo = body == null ? null : body.path("aadhaarNo").asText(null);
        String otp = body == null ? null : body.path("otp").asText(null);
        return service.uidaiVerifyEkyc(txnId, aadhaarNo, otp);
    }

    // ---- Rajasthan Jan Aadhaar ----

    @PostMapping("/janaadhaar/verify")
    @Operation(summary = "Simulate Rajasthan Jan Aadhaar family & Chiranjeevi/RGHS eligibility lookup")
    public Map<String, Object> verifyJanAadhaar(@RequestBody(required = false) JsonNode body) {
        return service.verifyJanAadhaar(body == null ? null : body.path("janAadhaarId").asText(null));
    }

    @GetMapping("/janaadhaar/family/{janAadhaarId}")
    public Map<String, Object> getJanAadhaarFamily(@PathVariable String janAadhaarId) {
        return service.verifyJanAadhaar(janAadhaarId);
    }

    // ---- ABDM M0 / M1 / M2 / M3 ----

    @PostMapping("/abdm/session")
    @Operation(summary = "Issue a dummy ABDM gateway bearer session token")
    public Map<String, Object> abdmSession() {
        return service.abdmSession();
    }

    @GetMapping("/abdm/hfr/{facilityId}")
    @Operation(summary = "Lookup dummy Health Facility Registry (HFR) profile")
    public Map<String, Object> abdmHfr(@PathVariable String facilityId) {
        return service.abdmHfrLookup(facilityId);
    }

    @GetMapping("/abdm/hpr/{hprId}")
    @Operation(summary = "Lookup dummy Healthcare Professionals Registry (HPR) doctor profile")
    public Map<String, Object> abdmHpr(@PathVariable String hprId) {
        return service.abdmHprLookup(hprId);
    }

    @PostMapping("/abdm/simulate/{milestone}")
    @Operation(summary = "Simulate an end-to-end ABDM milestone (M0/HFR, M1/ABHA, M2/HIP, M3/HIU) request + callback")
    public Map<String, Object> abdmSimulate(@PathVariable String milestone,
                                            @RequestBody(required = false) JsonNode body) {
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = body == null ? Map.of() : objectMapper.convertValue(body, Map.class);
        return service.abdmSimulateMilestone(milestone, payload);
    }

    // ---- eSanchar SMS & WhatsApp ----

    @PostMapping("/sms/send")
    @Operation(summary = "Send a dummy SMS via eSanchar sandbox (persists to queue and marks DELIVERED)")
    public Map<String, Object> sendSms(@RequestBody(required = false) JsonNode body) {
        String recipient = body == null ? null : body.path("recipient").asText(body.path("mobile").asText(null));
        String template = body == null ? null : body.path("template").asText(null);
        @SuppressWarnings("unchecked")
        Map<String, Object> vars = (body != null && body.has("vars") && body.get("vars").isObject())
                ? objectMapper.convertValue(body.get("vars"), Map.class) : Map.of();
        return service.sendDummySms(recipient, template, vars);
    }

    @PostMapping("/whatsapp/send")
    @Operation(summary = "Send a dummy WhatsApp Business message (persists to queue and marks DELIVERED)")
    public Map<String, Object> sendWhatsapp(@RequestBody(required = false) JsonNode body) {
        String recipient = body == null ? null : body.path("recipient").asText(body.path("mobile").asText(null));
        String template = body == null ? null : body.path("template").asText(null);
        @SuppressWarnings("unchecked")
        Map<String, Object> vars = (body != null && body.has("vars") && body.get("vars").isObject())
                ? objectMapper.convertValue(body.get("vars"), Map.class) : Map.of();
        return service.sendDummyWhatsapp(recipient, template, vars);
    }

    // ---- NHCX / Chiranjeevi / RGHS / PM-JAY ----

    @PostMapping("/nhcx/eligibility")
    @Operation(summary = "Simulate NHCX / Chiranjeevi / RGHS / PM-JAY coverage eligibility check")
    public Map<String, Object> nhcxEligibility(@RequestBody(required = false) JsonNode body) {
        String scheme = body == null ? null : body.path("schemeCode").asText(body.path("payerScheme").asText(null));
        String benId = body == null ? null : body.path("beneficiaryId").asText(body.path("janAadhaarId").asText(null));
        Long patientId = (body != null && body.hasNonNull("patientId")) ? body.path("patientId").asLong() : null;
        return service.nhcxEligibility(scheme, benId, patientId);
    }

    @PostMapping("/nhcx/preauth")
    @Operation(summary = "Simulate NHCX / Chiranjeevi pre-authorization auto-approval")
    public Map<String, Object> nhcxPreAuth(@RequestBody(required = false) JsonNode body) {
        String scheme = body == null ? null : body.path("schemeCode").asText(null);
        String pkg = body == null ? null : body.path("packageCode").asText(null);
        String benId = body == null ? null : body.path("beneficiaryId").asText(null);
        BigDecimal amt = (body != null && body.hasNonNull("requestedAmount")) ? body.path("requestedAmount").decimalValue() : null;
        return service.nhcxPreAuth(scheme, pkg, amt, benId);
    }

    @PostMapping("/nhcx/claim")
    @Operation(summary = "Simulate NHCX claim settlement with UTR reference")
    public Map<String, Object> nhcxClaim(@RequestBody(required = false) JsonNode body) {
        String ref = body == null ? null : body.path("claimRef").asText(null);
        BigDecimal amt = (body != null && body.hasNonNull("claimAmount")) ? body.path("claimAmount").decimalValue() : null;
        return service.nhcxClaimSettle(ref, amt);
    }

    // ---- PACS / DICOM ----

    @GetMapping("/pacs/worklist")
    @Operation(summary = "Return dummy DICOM Modality Worklist (MWL)")
    public Map<String, Object> pacsWorklist(@RequestParam(required = false) String modality) {
        return service.pacsWorklist(modality);
    }

    @GetMapping("/pacs/studies/{accessionNo}/viewer")
    @Operation(summary = "Return dummy PACS / Orthanc DICOM study viewer metadata")
    public Map<String, Object> pacsViewer(@PathVariable String accessionNo) {
        return service.pacsViewerMetadata(accessionNo);
    }

    // ---- e-Raktkosh ----

    @GetMapping("/eraktkosh/availability")
    @Operation(summary = "Query dummy e-Raktkosh regional blood bank stock availability")
    public Map<String, Object> eraktkosh(@RequestParam(required = false) String bloodGroup,
                                         @RequestParam(required = false) String district) {
        return service.eraktkoshAvailability(bloodGroup, district);
    }

    // ---- e-Aushadhi (RMSCL) ----

    @GetMapping("/eaushadhi/stock")
    @Operation(summary = "Query dummy RMSCL e-Aushadhi state drug warehouse stock")
    public Map<String, Object> eaushadhi(@RequestParam(required = false) String q) {
        return service.eaushadhiStock(q);
    }

    // ---- Payment Gateway (UPI / RajPay) ----

    @PostMapping("/payments/initiate")
    @Operation(summary = "Initiate a dummy UPI/Card payment order")
    public ResponseEntity<Map<String, Object>> initPayment(@RequestBody(required = false) JsonNode body) {
        BigDecimal amt = (body != null && body.hasNonNull("amount")) ? body.path("amount").decimalValue() : null;
        String billNo = body == null ? null : body.path("billNo").asText(null);
        String mode = body == null ? null : body.path("mode").asText("UPI");
        return ResponseEntity.status(201).body(service.initiatePayment(amt, billNo, mode));
    }

    @PostMapping("/payments/verify")
    @Operation(summary = "Verify/capture a dummy payment order")
    public Map<String, Object> verifyPayment(@RequestBody JsonNode body) {
        String orderId = body == null ? null : body.path("orderId").asText(null);
        boolean fail = body != null && body.path("simulateFailure").asBoolean(false);
        return service.verifyPayment(orderId, fail);
    }

    // ---- LIS Analyzer HL7 ----

    @PostMapping("/lis/simulate-result")
    @Operation(summary = "Generate & parse a dummy HL7 v2 ORU^R01 lab analyzer result (CBC, LFT, KFT)")
    public Map<String, Object> lisResult(@RequestBody(required = false) JsonNode body) {
        String pid = body == null ? null : body.path("patientId").asText(null);
        String barcode = body == null ? null : body.path("sampleBarcode").asText(null);
        String panel = body == null ? null : body.path("panel").asText("CBC");
        return service.simulateLisResult(pid, barcode, panel);
    }
}
