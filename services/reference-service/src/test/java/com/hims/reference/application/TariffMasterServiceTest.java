package com.hims.reference.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.reference.application.exceptions.InvalidMasterRequestException;
import com.hims.reference.application.exceptions.MasterNotFoundException;
import com.hims.reference.domain.model.HealthPlanMaster;
import com.hims.reference.domain.model.PackageMaster;
import com.hims.reference.domain.model.TariffMaster;
import com.hims.reference.domain.repository.HealthPlanMasterRepository;
import com.hims.reference.domain.repository.PackageMasterRepository;
import com.hims.reference.domain.repository.TariffMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TariffMasterServiceTest {

    @Mock private TariffMasterRepository tariffRepo;
    @Mock private PackageMasterRepository packageRepo;
    @Mock private HealthPlanMasterRepository planRepo;

    private final ObjectMapper mapper = new ObjectMapper();
    private TariffMasterService service;

    @BeforeEach
    void setUp() {
        service = new TariffMasterService(tariffRepo, packageRepo, planRepo, mapper);
    }

    @Test
    void createTariff_ok() throws Exception {
        when(tariffRepo.nextId()).thenReturn(10L);
        when(tariffRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var body = mapper.readTree("""
                {"serviceId":101,"serviceName":"OPD Consultation","serviceCategory":"CONSULTATION",
                 "baseRate":500,"copayPercent":20,"discountPercent":10,"status":"ACTIVE"}
                """);
        Map<String, Object> dto = service.createTariff(body);
        assertThat(dto.get("id")).isEqualTo(10L);
        assertThat(dto.get("serviceCategory")).isEqualTo("CONSULTATION");
        assertThat(dto.get("baseRate")).isEqualTo(new BigDecimal("500.00"));
        assertThat(dto.get("copayPercent")).isEqualTo(new BigDecimal("20.00"));
    }

    @Test
    void createTariff_invalidCategory_throws() throws Exception {
        var body = mapper.readTree("""
                {"serviceId":1,"serviceName":"X","serviceCategory":"INVALID","baseRate":100}
                """);
        assertThatThrownBy(() -> service.createTariff(body))
                .isInstanceOf(InvalidMasterRequestException.class);
    }

    @Test
    void calculateCopay_withPlanExclusion_patientPaysFull() {
        TariffMaster t = new TariffMaster();
        t.setId(1L); t.setServiceId(50L); t.setServiceName("MRI Brain");
        t.setServiceCategory("RADIOLOGY"); t.setBaseRate(new BigDecimal("5000.00"));
        t.setCopayPercent(new BigDecimal("10.00")); t.setDiscountPercent(BigDecimal.ZERO);
        t.setIsBillDiscApplicable(true); t.setDocStatus("ACTIVE");

        HealthPlanMaster hp = new HealthPlanMaster();
        hp.setId(2L); hp.setDocStatus("ACTIVE"); hp.setCoveragePercent(new BigDecimal("80.00"));
        hp.setExclusionsJson("[\"RADIOLOGY\"]");

        when(tariffRepo.findById(1L)).thenReturn(Optional.of(t));
        when(planRepo.findById(2L)).thenReturn(Optional.of(hp));

        Map<String, Object> calc = service.calculateCopay(1L, 2L, 35, 1L, BigDecimal.ONE);
        assertThat(calc.get("excluded")).isEqualTo(true);
        assertThat(calc.get("insurerShare")).isEqualTo(new BigDecimal("0.00"));
        assertThat(calc.get("patientCopay")).isEqualTo(new BigDecimal("5000.00"));
    }

    @Test
    void calculateCopay_withMaxCoverageCap() {
        TariffMaster t = new TariffMaster();
        t.setId(1L); t.setServiceId(51L); t.setServiceName("Surgery");
        t.setServiceCategory("PROCEDURE"); t.setBaseRate(new BigDecimal("10000.00"));
        t.setCopayPercent(new BigDecimal("10.00")); t.setDiscountPercent(BigDecimal.ZERO);
        t.setIsBillDiscApplicable(true); t.setDocStatus("ACTIVE");

        HealthPlanMaster hp = new HealthPlanMaster();
        hp.setId(3L); hp.setDocStatus("ACTIVE"); hp.setCoveragePercent(new BigDecimal("90.00"));
        hp.setMaxCoverageAmount(new BigDecimal("5000.00")); hp.setExclusionsJson("[]");

        when(tariffRepo.findById(1L)).thenReturn(Optional.of(t));
        when(planRepo.findById(3L)).thenReturn(Optional.of(hp));

        Map<String, Object> calc = service.calculateCopay(1L, 3L, 40, 1L, BigDecimal.ONE);
        assertThat(calc.get("reason")).isEqualTo("CAPPED_AT_MAX_COVERAGE");
        assertThat(calc.get("insurerShare")).isEqualTo(new BigDecimal("5000.00"));
        assertThat(calc.get("patientCopay")).isEqualTo(new BigDecimal("5000.00"));
    }

    @Test
    void calculateCopay_ageIneligible() {
        TariffMaster t = new TariffMaster();
        t.setId(1L); t.setServiceId(52L); t.setServiceName("Checkup");
        t.setServiceCategory("CONSULTATION"); t.setBaseRate(new BigDecimal("500.00"));
        t.setCopayPercent(BigDecimal.ZERO); t.setDiscountPercent(BigDecimal.ZERO);
        t.setIsBillDiscApplicable(true); t.setDocStatus("ACTIVE");

        HealthPlanMaster hp = new HealthPlanMaster();
        hp.setId(4L); hp.setDocStatus("ACTIVE"); hp.setIsAgeRequired(true);
        hp.setFromAge(60); hp.setToAge(100); hp.setCoveragePercent(new BigDecimal("100.00"));

        when(tariffRepo.findById(1L)).thenReturn(Optional.of(t));
        when(planRepo.findById(4L)).thenReturn(Optional.of(hp));

        Map<String, Object> calc = service.calculateCopay(1L, 4L, 25, 1L, BigDecimal.ONE);
        assertThat(calc.get("eligible")).isEqualTo(false);
        assertThat(calc.get("reason")).isEqualTo("AGE_INELIGIBLE");
        assertThat(calc.get("patientCopay")).isEqualTo(new BigDecimal("500.00"));
    }

    @Test
    void packageClassRate_overrideAndFallback() {
        PackageMaster p = new PackageMaster();
        p.setId(5L); p.setPackageCode("PKG-CABG"); p.setSellPrice(new BigDecimal("120000.00"));
        p.setClassRatesJson("[{\"classId\":2,\"className\":\"DELUXE\",\"rate\":150000.00}]");
        when(packageRepo.findById(5L)).thenReturn(Optional.of(p));

        Map<String, Object> deluxe = service.resolvePackageClassRate(5L, 2L);
        assertThat(deluxe.get("source")).isEqualTo("CLASS_OVERRIDE");
        assertThat(String.valueOf(deluxe.get("rate"))).startsWith("150000");

        Map<String, Object> general = service.resolvePackageClassRate(5L, 99L);
        assertThat(general.get("source")).isEqualTo("DEFAULT_SELL_PRICE");
        assertThat(general.get("rate")).isEqualTo(new BigDecimal("120000.00"));
    }

    @Test
    void createPackage_emptyServices_throws() throws Exception {
        var body = mapper.readTree("""
                {"packageCode":"P1","packageName":"Basic","totalValue":1000,"sellPrice":900,"services":[]}
                """);
        assertThatThrownBy(() -> service.createPackage(body))
                .isInstanceOf(InvalidMasterRequestException.class);
    }

    @Test
    void getTariff_missing_throws() {
        when(tariffRepo.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getTariff(999L)).isInstanceOf(MasterNotFoundException.class);
    }
}
