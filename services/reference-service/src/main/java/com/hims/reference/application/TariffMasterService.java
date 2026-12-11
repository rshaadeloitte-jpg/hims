package com.hims.reference.application;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.reference.application.exceptions.InvalidMasterRequestException;
import com.hims.reference.application.exceptions.MasterNotFoundException;
import com.hims.reference.domain.model.HealthPlanMaster;
import com.hims.reference.domain.model.PackageMaster;
import com.hims.reference.domain.model.TariffMaster;
import com.hims.reference.domain.repository.HealthPlanMasterRepository;
import com.hims.reference.domain.repository.PackageMasterRepository;
import com.hims.reference.domain.repository.TariffMasterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * M05 Tariff, Package, Health Plan & Copay rules engine.
 * Ports legacy business rules from TariffServiceImpl, M_TARIFFCOPAYDETAILS,
 * M_TARIFFPACKAGECLASSWISERATES, and M_PLANMASTER.
 */
@Service
public class TariffMasterService {

    private static final long ACTOR = 1L;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public static final List<String> SERVICE_CATEGORIES = List.of(
            "CONSULTATION",
            "DIAGNOSTIC",
            "PROCEDURE",
            "ROOM_CHARGE",
            "PHARMACY",
            "LABORATORY",
            "RADIOLOGY",
            "PACKAGE",
            "MISCELLANEOUS"
    );
    private static final Set<String> VALID_CATEGORIES = Set.copyOf(SERVICE_CATEGORIES);

    private final TariffMasterRepository tariffRepo;
    private final PackageMasterRepository packageRepo;
    private final HealthPlanMasterRepository planRepo;
    private final ObjectMapper objectMapper;

    public TariffMasterService(
            TariffMasterRepository tariffRepo,
            PackageMasterRepository packageRepo,
            HealthPlanMasterRepository planRepo,
            ObjectMapper objectMapper) {
        this.tariffRepo = tariffRepo;
        this.packageRepo = packageRepo;
        this.planRepo = planRepo;
        this.objectMapper = objectMapper;
    }

    public List<String> listServiceCategories() {
        return SERVICE_CATEGORIES;
    }

    // ---- Tariffs ------------------------------------------------------------

    @Transactional
    public Map<String, Object> createTariff(JsonNode body) {
        validateNotNull(body);
        long serviceId = requirePositiveLong(body, "serviceId");
        String serviceName = requireText(body, "serviceName");
        String category = validateCategory(requireText(body, "serviceCategory"));
        BigDecimal baseRate = requireNonNegativeDecimal(body, "baseRate");
        BigDecimal copayPercent = optionalPercent(body, "copayPercent", BigDecimal.ZERO);
        BigDecimal discountPercent = optionalPercent(body, "discountPercent", BigDecimal.ZERO);
        boolean billDisc = !body.has("isBillDiscApplicable") || body.path("isBillDiscApplicable").asBoolean(true);
        String pkgClass = optionalText(body, "packageClass");
        String status = validateStatus(optionalText(body, "status"));

        TariffMaster t = new TariffMaster();
        t.setId(tariffRepo.nextId());
        t.setServiceId(serviceId);
        t.setServiceName(serviceName);
        t.setServiceCategory(category);
        t.setBaseRate(baseRate);
        t.setCopayPercent(copayPercent);
        t.setDiscountPercent(discountPercent);
        t.setIsBillDiscApplicable(billDisc);
        t.setPackageClass(pkgClass);
        t.setDocStatus(status);
        t.setUnitId(optionalLong(body, "unitId"));
        stampCreate(t);
        return toTariffDto(tariffRepo.save(t));
    }

    @Transactional
    public Map<String, Object> updateTariff(long id, JsonNode body) {
        validateNotNull(body);
        TariffMaster t = loadTariff(id);
        if (body.has("serviceId") && !body.path("serviceId").isNull()) {
            t.setServiceId(requirePositiveLong(body, "serviceId"));
        }
        if (body.has("serviceName") && !body.path("serviceName").isNull()) {
            t.setServiceName(requireText(body, "serviceName"));
        }
        if (body.has("serviceCategory") && !body.path("serviceCategory").isNull()) {
            t.setServiceCategory(validateCategory(requireText(body, "serviceCategory")));
        }
        if (body.has("baseRate") && !body.path("baseRate").isNull()) {
            t.setBaseRate(requireNonNegativeDecimal(body, "baseRate"));
        }
        if (body.has("copayPercent") && !body.path("copayPercent").isNull()) {
            t.setCopayPercent(optionalPercent(body, "copayPercent", BigDecimal.ZERO));
        }
        if (body.has("discountPercent") && !body.path("discountPercent").isNull()) {
            t.setDiscountPercent(optionalPercent(body, "discountPercent", BigDecimal.ZERO));
        }
        if (body.has("isBillDiscApplicable") && !body.path("isBillDiscApplicable").isNull()) {
            t.setIsBillDiscApplicable(body.path("isBillDiscApplicable").asBoolean(true));
        }
        if (body.has("packageClass")) {
            t.setPackageClass(optionalText(body, "packageClass"));
        }
        if (body.has("status") && !body.path("status").isNull()) {
            t.setDocStatus(validateStatus(body.path("status").asText()));
        }
        t.setUpdatedby(ACTOR);
        t.setUpdateddatetime(now());
        return toTariffDto(tariffRepo.save(t));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getTariff(long id) {
        return toTariffDto(loadTariff(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> searchTariffs(String serviceCategory, String search, String status, int page, int size) {
        String catNorm = blankToNull(serviceCategory);
        String searchNorm = blankToNull(search);
        String statusNorm = blankToNull(status);
        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? 50 : Math.min(size, 500);

        List<TariffMaster> filtered = tariffRepo.findAll().stream()
                .filter(t -> catNorm == null || catNorm.equalsIgnoreCase(t.getServiceCategory()))
                .filter(t -> statusNorm == null || statusNorm.equalsIgnoreCase(t.getDocStatus()))
                .filter(t -> searchNorm == null || (t.getServiceName() != null
                        && t.getServiceName().toLowerCase(Locale.ROOT).contains(searchNorm.toLowerCase(Locale.ROOT))))
                .toList();

        int from = Math.min(safePage * safeSize, filtered.size());
        int to = Math.min(from + safeSize, filtered.size());
        return filtered.subList(from, to).stream().map(this::toTariffDto).toList();
    }

    /**
     * Legacy copay & health-plan coverage rules engine (M_TARIFFCOPAYDETAILS + M_PLANMASTER).
     */
    @Transactional(readOnly = true)
    public Map<String, Object> calculateCopay(long tariffId, Long healthPlanId, Integer patientAge, Long patientGenderId, BigDecimal qty) {
        TariffMaster tariff = loadTariff(tariffId);
        BigDecimal quantity = (qty == null || qty.signum() <= 0) ? BigDecimal.ONE : qty;
        BigDecimal gross = tariff.getBaseRate().multiply(quantity).setScale(2, RoundingMode.HALF_UP);

        BigDecimal discountPct = Boolean.TRUE.equals(tariff.getIsBillDiscApplicable())
                ? zeroIfNull(tariff.getDiscountPercent())
                : BigDecimal.ZERO;
        BigDecimal discountAmt = pct(gross, discountPct);
        BigDecimal netCharge = gross.subtract(discountAmt).setScale(2, RoundingMode.HALF_UP);

        BigDecimal tariffCopayPct = zeroIfNull(tariff.getCopayPercent());
        BigDecimal insurerShare = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal patientCopay = netCharge;
        boolean excluded = false;
        boolean eligible = true;
        String reason = "SELF_PAY";

        if (healthPlanId != null) {
            HealthPlanMaster plan = loadHealthPlan(healthPlanId);
            if (!"ACTIVE".equalsIgnoreCase(plan.getDocStatus())) {
                eligible = false;
                reason = "PLAN_INACTIVE";
            } else if (Boolean.TRUE.equals(plan.getIsGenderSpecific())
                    && plan.getGenderId() != null
                    && patientGenderId != null
                    && !plan.getGenderId().equals(patientGenderId)) {
                eligible = false;
                reason = "GENDER_INELIGIBLE";
            } else if (Boolean.TRUE.equals(plan.getIsAgeRequired()) && patientAge != null
                    && ((plan.getFromAge() != null && patientAge < plan.getFromAge())
                    || (plan.getToAge() != null && patientAge > plan.getToAge()))) {
                eligible = false;
                reason = "AGE_INELIGIBLE";
            } else {
                List<String> exclusions = parseStringList(plan.getExclusionsJson());
                boolean isExcluded = exclusions.stream().anyMatch(ex ->
                        ex.equalsIgnoreCase(tariff.getServiceCategory())
                                || ex.equalsIgnoreCase(tariff.getServiceName())
                                || ex.equals(String.valueOf(tariff.getServiceId())));
                if (isExcluded) {
                    excluded = true;
                    reason = "SERVICE_EXCLUDED_BY_PLAN";
                } else if (Boolean.TRUE.equals(plan.getIsFree())) {
                    insurerShare = netCharge;
                    patientCopay = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                    reason = "FREE_PLAN";
                } else {
                    // Combine plan coverage % and tariff copay %:
                    // Effective patient copay % = max(tariffCopay%, 100 - planCoverage%)
                    BigDecimal planCoveragePct = zeroIfNull(plan.getCoveragePercent());
                    BigDecimal planInsurerMaxPct = HUNDRED.subtract(tariffCopayPct).min(planCoveragePct).max(BigDecimal.ZERO);
                    BigDecimal rawInsurerShare = pct(netCharge, planInsurerMaxPct);
                    if (plan.getMaxCoverageAmount() != null && rawInsurerShare.compareTo(plan.getMaxCoverageAmount()) > 0) {
                        insurerShare = plan.getMaxCoverageAmount().setScale(2, RoundingMode.HALF_UP);
                        reason = "CAPPED_AT_MAX_COVERAGE";
                    } else {
                        insurerShare = rawInsurerShare;
                        reason = "COVERED";
                    }
                    patientCopay = netCharge.subtract(insurerShare).setScale(2, RoundingMode.HALF_UP);
                }
            }
        } else if (tariffCopayPct.signum() > 0) {
            patientCopay = pct(netCharge, tariffCopayPct);
            insurerShare = netCharge.subtract(patientCopay).setScale(2, RoundingMode.HALF_UP);
            reason = "TARIFF_COPAY_APPLIED";
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("tariffId", tariff.getId());
        res.put("serviceId", tariff.getServiceId());
        res.put("serviceName", tariff.getServiceName());
        res.put("serviceCategory", tariff.getServiceCategory());
        res.put("healthPlanId", healthPlanId);
        res.put("grossAmount", gross);
        res.put("discountPercent", discountPct);
        res.put("discountAmount", discountAmt);
        res.put("netCharge", netCharge);
        res.put("insurerShare", insurerShare);
        res.put("patientCopay", patientCopay);
        res.put("eligible", eligible);
        res.put("excluded", excluded);
        res.put("reason", reason);
        return res;
    }

    // ---- Packages -----------------------------------------------------------

    @Transactional
    public Map<String, Object> createPackage(JsonNode body) {
        validateNotNull(body);
        String code = requireText(body, "packageCode");
        String name = requireText(body, "packageName");
        BigDecimal totalValue = requireNonNegativeDecimal(body, "totalValue");
        BigDecimal sellPrice = requirePositiveDecimal(body, "sellPrice");
        JsonNode servicesNode = body.path("services");
        if (!servicesNode.isArray() || servicesNode.isEmpty()) {
            throw new InvalidMasterRequestException("BEXA003", "At least one service is required in package");
        }
        if (packageRepo.findByPackageCode(code).isPresent()) {
            throw new InvalidMasterRequestException("BEXA003", "Duplicate packageCode: " + code);
        }

        PackageMaster p = new PackageMaster();
        p.setId(packageRepo.nextId());
        p.setPackageCode(code);
        p.setPackageName(name);
        p.setDescription(optionalText(body, "description"));
        p.setTotalValue(totalValue);
        p.setSellPrice(sellPrice);
        p.setServicesJson(toJson(servicesNode));
        p.setPlansJson(body.has("plans") && body.path("plans").isArray() ? toJson(body.path("plans")) : "[]");
        p.setClassRatesJson(body.has("classRates") && body.path("classRates").isArray() ? toJson(body.path("classRates")) : "[]");
        p.setDocStatus(validateStatus(optionalText(body, "status")));
        p.setUnitId(optionalLong(body, "unitId"));
        stampCreate(p);
        return toPackageDto(packageRepo.save(p));
    }

    @Transactional
    public Map<String, Object> updatePackage(long id, JsonNode body) {
        validateNotNull(body);
        PackageMaster p = loadPackage(id);
        if (body.has("packageCode") && !body.path("packageCode").isNull()) {
            p.setPackageCode(requireText(body, "packageCode"));
        }
        if (body.has("packageName") && !body.path("packageName").isNull()) {
            p.setPackageName(requireText(body, "packageName"));
        }
        if (body.has("description")) {
            p.setDescription(optionalText(body, "description"));
        }
        if (body.has("totalValue") && !body.path("totalValue").isNull()) {
            p.setTotalValue(requireNonNegativeDecimal(body, "totalValue"));
        }
        if (body.has("sellPrice") && !body.path("sellPrice").isNull()) {
            p.setSellPrice(requirePositiveDecimal(body, "sellPrice"));
        }
        if (body.has("services") && body.path("services").isArray()) {
            if (body.path("services").isEmpty()) {
                throw new InvalidMasterRequestException("BEXA003", "At least one service is required in package");
            }
            p.setServicesJson(toJson(body.path("services")));
        }
        if (body.has("plans") && body.path("plans").isArray()) {
            p.setPlansJson(toJson(body.path("plans")));
        }
        if (body.has("classRates") && body.path("classRates").isArray()) {
            p.setClassRatesJson(toJson(body.path("classRates")));
        }
        if (body.has("status") && !body.path("status").isNull()) {
            p.setDocStatus(validateStatus(body.path("status").asText()));
        }
        p.setUpdatedby(ACTOR);
        p.setUpdateddatetime(now());
        return toPackageDto(packageRepo.save(p));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPackage(long id) {
        return toPackageDto(loadPackage(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPackages(String status) {
        String s = blankToNull(status);
        List<PackageMaster> all = s == null ? packageRepo.findAll() : packageRepo.findByDocStatus(s.toUpperCase(Locale.ROOT));
        return all.stream().map(this::toPackageDto).toList();
    }

    /**
     * Resolves package class-wise rate (M_TARIFFPACKAGECLASSWISERATES parity), falling back to sellPrice.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> resolvePackageClassRate(long packageId, long classId) {
        PackageMaster pkg = loadPackage(packageId);
        List<Map<String, Object>> classRates = parseMapList(pkg.getClassRatesJson());
        for (Map<String, Object> cr : classRates) {
            Object cid = cr.get("classId");
            if (cid != null && Long.parseLong(String.valueOf(cid)) == classId) {
                Map<String, Object> out = new LinkedHashMap<>(cr);
                out.put("packageId", pkg.getId());
                out.put("packageCode", pkg.getPackageCode());
                out.put("source", "CLASS_OVERRIDE");
                return out;
            }
        }
        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("packageId", pkg.getId());
        fallback.put("packageCode", pkg.getPackageCode());
        fallback.put("classId", classId);
        fallback.put("rate", pkg.getSellPrice());
        fallback.put("source", "DEFAULT_SELL_PRICE");
        return fallback;
    }

    // ---- Health Plans -------------------------------------------------------

    @Transactional
    public Map<String, Object> createHealthPlan(JsonNode body) {
        validateNotNull(body);
        String code = requireText(body, "planCode");
        String name = requireText(body, "planName");
        long companyId = requirePositiveLong(body, "companyId");
        BigDecimal coveragePct = optionalPercent(body, "coveragePercent", HUNDRED);
        BigDecimal maxCoverage = optionalNonNegativeDecimal(body, "maxCoverageAmount");
        if (planRepo.findByPlanCode(code).isPresent()) {
            throw new InvalidMasterRequestException("BEXA003", "Duplicate planCode: " + code);
        }

        HealthPlanMaster hp = new HealthPlanMaster();
        hp.setId(planRepo.nextId());
        hp.setPlanCode(code);
        hp.setPlanName(name);
        hp.setCompanyId(companyId);
        hp.setCoveragePercent(coveragePct);
        hp.setMaxCoverageAmount(maxCoverage);
        hp.setExclusionsJson(body.has("exclusions") && body.path("exclusions").isArray() ? toJson(body.path("exclusions")) : "[]");
        hp.setIsGenderSpecific(body.path("isGenderSpecific").asBoolean(false));
        hp.setGenderId(optionalLong(body, "genderId"));
        hp.setIsCardNoNeeded(body.path("isCardNoNeeded").asBoolean(false));
        hp.setIsFree(body.path("isFree").asBoolean(false));
        hp.setIsAgeRequired(body.path("isAgeRequired").asBoolean(false));
        hp.setFromAge(optionalInt(body, "fromAge"));
        hp.setToAge(optionalInt(body, "toAge"));
        hp.setDocStatus(validateStatus(optionalText(body, "status")));
        hp.setUnitId(optionalLong(body, "unitId"));
        stampCreate(hp);
        return toHealthPlanDto(planRepo.save(hp));
    }

    @Transactional
    public Map<String, Object> updateHealthPlan(long id, JsonNode body) {
        validateNotNull(body);
        HealthPlanMaster hp = loadHealthPlan(id);
        if (body.has("planCode") && !body.path("planCode").isNull()) {
            hp.setPlanCode(requireText(body, "planCode"));
        }
        if (body.has("planName") && !body.path("planName").isNull()) {
            hp.setPlanName(requireText(body, "planName"));
        }
        if (body.has("companyId") && !body.path("companyId").isNull()) {
            hp.setCompanyId(requirePositiveLong(body, "companyId"));
        }
        if (body.has("coveragePercent") && !body.path("coveragePercent").isNull()) {
            hp.setCoveragePercent(optionalPercent(body, "coveragePercent", HUNDRED));
        }
        if (body.has("maxCoverageAmount")) {
            hp.setMaxCoverageAmount(optionalNonNegativeDecimal(body, "maxCoverageAmount"));
        }
        if (body.has("exclusions") && body.path("exclusions").isArray()) {
            hp.setExclusionsJson(toJson(body.path("exclusions")));
        }
        if (body.has("isGenderSpecific")) hp.setIsGenderSpecific(body.path("isGenderSpecific").asBoolean(false));
        if (body.has("genderId")) hp.setGenderId(optionalLong(body, "genderId"));
        if (body.has("isCardNoNeeded")) hp.setIsCardNoNeeded(body.path("isCardNoNeeded").asBoolean(false));
        if (body.has("isFree")) hp.setIsFree(body.path("isFree").asBoolean(false));
        if (body.has("isAgeRequired")) hp.setIsAgeRequired(body.path("isAgeRequired").asBoolean(false));
        if (body.has("fromAge")) hp.setFromAge(optionalInt(body, "fromAge"));
        if (body.has("toAge")) hp.setToAge(optionalInt(body, "toAge"));
        if (body.has("status") && !body.path("status").isNull()) {
            hp.setDocStatus(validateStatus(body.path("status").asText()));
        }
        hp.setUpdatedby(ACTOR);
        hp.setUpdateddatetime(now());
        return toHealthPlanDto(planRepo.save(hp));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getHealthPlan(long id) {
        return toHealthPlanDto(loadHealthPlan(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listHealthPlans(Long companyId, String status) {
        List<HealthPlanMaster> list = companyId != null ? planRepo.findByCompanyId(companyId) : planRepo.findAll();
        String s = blankToNull(status);
        return list.stream()
                .filter(p -> s == null || s.equalsIgnoreCase(p.getDocStatus()))
                .map(this::toHealthPlanDto)
                .toList();
    }

    // ---- Internal helpers ---------------------------------------------------

    private TariffMaster loadTariff(long id) {
        return tariffRepo.findById(id)
                .orElseThrow(() -> new MasterNotFoundException("NOT_FOUND", "Tariff not found: " + id));
    }

    private PackageMaster loadPackage(long id) {
        return packageRepo.findById(id)
                .orElseThrow(() -> new MasterNotFoundException("NOT_FOUND", "Package not found: " + id));
    }

    private HealthPlanMaster loadHealthPlan(long id) {
        return planRepo.findById(id)
                .orElseThrow(() -> new MasterNotFoundException("NOT_FOUND", "Health plan not found: " + id));
    }

    private Map<String, Object> toTariffDto(TariffMaster t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("serviceId", t.getServiceId());
        m.put("serviceName", t.getServiceName());
        m.put("serviceCategory", t.getServiceCategory());
        m.put("baseRate", t.getBaseRate());
        m.put("copayPercent", t.getCopayPercent());
        m.put("discountPercent", t.getDiscountPercent());
        m.put("isBillDiscApplicable", t.getIsBillDiscApplicable());
        m.put("packageClass", t.getPackageClass());
        m.put("status", t.getDocStatus());
        m.put("unitId", t.getUnitId());
        return m;
    }

    private Map<String, Object> toPackageDto(PackageMaster p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("packageCode", p.getPackageCode());
        m.put("packageName", p.getPackageName());
        m.put("description", p.getDescription());
        m.put("totalValue", p.getTotalValue());
        m.put("sellPrice", p.getSellPrice());
        m.put("services", parseMapList(p.getServicesJson()));
        m.put("plans", parseMapList(p.getPlansJson()));
        m.put("classRates", parseMapList(p.getClassRatesJson()));
        m.put("status", p.getDocStatus());
        m.put("unitId", p.getUnitId());
        return m;
    }

    private Map<String, Object> toHealthPlanDto(HealthPlanMaster hp) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", hp.getId());
        m.put("planCode", hp.getPlanCode());
        m.put("planName", hp.getPlanName());
        m.put("companyId", hp.getCompanyId());
        m.put("coveragePercent", hp.getCoveragePercent());
        m.put("maxCoverageAmount", hp.getMaxCoverageAmount());
        m.put("exclusions", parseStringList(hp.getExclusionsJson()));
        m.put("isGenderSpecific", hp.getIsGenderSpecific());
        m.put("genderId", hp.getGenderId());
        m.put("isCardNoNeeded", hp.getIsCardNoNeeded());
        m.put("isFree", hp.getIsFree());
        m.put("isAgeRequired", hp.getIsAgeRequired());
        m.put("fromAge", hp.getFromAge());
        m.put("toAge", hp.getToAge());
        m.put("status", hp.getDocStatus());
        m.put("unitId", hp.getUnitId());
        return m;
    }

    private String toJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new InvalidMasterRequestException("BEXA003", "Invalid JSON payload");
        }
    }

    private List<Map<String, Object>> parseMapList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private static BigDecimal pct(BigDecimal base, BigDecimal percent) {
        return base.multiply(percent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zeroIfNull(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static void validateNotNull(JsonNode body) {
        if (body == null || body.isNull()) {
            throw new InvalidMasterRequestException("BEXA003", "Request body is required");
        }
    }

    private static String requireText(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull() || v.asText().isBlank()) {
            throw new InvalidMasterRequestException("BEXA003", field + " is required");
        }
        return v.asText().trim();
    }

    private static String optionalText(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull()) return null;
        String s = v.asText().trim();
        return s.isEmpty() ? null : s;
    }

    private static long requirePositiveLong(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull() || v.asLong(0L) <= 0L) {
            throw new InvalidMasterRequestException("BEXA003", field + " must be a positive integer");
        }
        return v.asLong();
    }

    private static Long optionalLong(JsonNode body, String field) {
        JsonNode v = body.path(field);
        return (v.isMissingNode() || v.isNull()) ? null : v.asLong();
    }

    private static Integer optionalInt(JsonNode body, String field) {
        JsonNode v = body.path(field);
        return (v.isMissingNode() || v.isNull()) ? null : v.asInt();
    }

    private static BigDecimal requireNonNegativeDecimal(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull() || !v.isNumber()) {
            throw new InvalidMasterRequestException("BEXA003", field + " is required");
        }
        BigDecimal d = v.decimalValue();
        if (d.signum() < 0) {
            throw new InvalidMasterRequestException("BEXA003", field + " must be >= 0");
        }
        return d.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal requirePositiveDecimal(JsonNode body, String field) {
        BigDecimal d = requireNonNegativeDecimal(body, field);
        if (d.signum() <= 0) {
            throw new InvalidMasterRequestException("BEXA003", field + " must be > 0");
        }
        return d;
    }

    private static BigDecimal optionalNonNegativeDecimal(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull()) return null;
        BigDecimal d = v.decimalValue();
        if (d.signum() < 0) {
            throw new InvalidMasterRequestException("BEXA003", field + " must be >= 0");
        }
        return d.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal optionalPercent(JsonNode body, String field, BigDecimal defaultVal) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull()) return defaultVal;
        BigDecimal d = v.decimalValue();
        if (d.signum() < 0 || d.compareTo(HUNDRED) > 0) {
            throw new InvalidMasterRequestException("BEXA003", field + " must be between 0 and 100");
        }
        return d.setScale(2, RoundingMode.HALF_UP);
    }

    private static String validateCategory(String cat) {
        String norm = cat.trim().toUpperCase(Locale.ROOT);
        if (!VALID_CATEGORIES.contains(norm)) {
            throw new InvalidMasterRequestException("BEXA003", "Invalid serviceCategory: " + cat);
        }
        return norm;
    }

    private static String validateStatus(String status) {
        if (status == null || status.isBlank()) return "ACTIVE";
        String norm = status.trim().toUpperCase(Locale.ROOT);
        if (!"ACTIVE".equals(norm) && !"INACTIVE".equals(norm)) {
            throw new InvalidMasterRequestException("BEXA003", "status must be ACTIVE or INACTIVE");
        }
        return norm;
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static Timestamp now() {
        return Timestamp.from(Instant.now());
    }

    private static void stampCreate(TariffMaster t) {
        Timestamp ts = now();
        t.setAddedby(ACTOR); t.setAddeddatetime(ts);
        t.setUpdatedby(ACTOR); t.setUpdateddatetime(ts);
        t.setActiveFlag(true); t.setSynchronizedd(false);
    }

    private static void stampCreate(PackageMaster p) {
        Timestamp ts = now();
        p.setAddedby(ACTOR); p.setAddeddatetime(ts);
        p.setUpdatedby(ACTOR); p.setUpdateddatetime(ts);
        p.setActiveFlag(true); p.setSynchronizedd(false);
    }

    private static void stampCreate(HealthPlanMaster hp) {
        Timestamp ts = now();
        hp.setAddedby(ACTOR); hp.setAddeddatetime(ts);
        hp.setUpdatedby(ACTOR); hp.setUpdateddatetime(ts);
        hp.setActiveFlag(true); hp.setSynchronizedd(false);
    }
}
