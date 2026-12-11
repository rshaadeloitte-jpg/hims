package com.hims.adt.application;

import com.hims.adt.domain.model.Admission;
import com.hims.adt.domain.model.Bed;
import com.hims.adt.domain.model.BedAutoChargeLog;
import com.hims.adt.domain.model.Ward;
import com.hims.adt.domain.repository.AdmissionRepository;
import com.hims.adt.domain.repository.BedAutoChargeLogRepository;
import com.hims.adt.domain.repository.BedRepository;
import com.hims.adt.domain.repository.WardRepository;
import com.hims.adt.infrastructure.eventbus.PgEventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BedAutoChargeJobTest {

    @Mock private AdmissionRepository admissionRepo;
    @Mock private BedRepository bedRepo;
    @Mock private WardRepository wardRepo;
    @Mock private BedAutoChargeLogRepository logRepo;
    @Mock private PgEventBus eventBus;

    private BedAutoChargeJob job;

    @BeforeEach
    void setUp() {
        job = new BedAutoChargeJob(admissionRepo, bedRepo, wardRepo, logRepo, eventBus, true, "ihms.ordering.events");
    }

    @Test
    void postDailyBedCharges_chargesCensusBedAndSkipsNonCensusAndDuplicate() {
        LocalDate date = LocalDate.of(2026, 12, 11);

        Admission a1 = new Admission();
        a1.setAdmissionId(10L); a1.setPatientId(100L); a1.setBedId(1L); a1.setWardId(1L);

        Admission a2 = new Admission(); // non-census bed
        a2.setAdmissionId(11L); a2.setPatientId(101L); a2.setBedId(2L); a2.setWardId(1L);

        Admission a3 = new Admission(); // already charged today
        a3.setAdmissionId(12L); a3.setPatientId(102L); a3.setBedId(3L); a3.setWardId(1L);

        Admission a4 = new Admission(); // interim unbedded
        a4.setAdmissionId(13L); a4.setPatientId(103L); a4.setBedId(null); a4.setWardId(1L);

        Bed b1 = new Bed(); b1.setBedId(1L); b1.setBedNo("ICU-01"); b1.setCategory("ICU"); b1.setIsnoncensus(false);
        Bed b2 = new Bed(); b2.setBedId(2L); b2.setBedNo("DAY-01"); b2.setCategory("DAYCARE"); b2.setIsnoncensus(true);
        Ward w1 = new Ward(); w1.setWardId(1L); w1.setIscensus(true);

        when(admissionRepo.search(null, true)).thenReturn(List.of(a1, a2, a3, a4));
        when(logRepo.existsByAdmissionIdAndChargeDate(10L, Date.valueOf(date))).thenReturn(false);
        when(logRepo.existsByAdmissionIdAndChargeDate(11L, Date.valueOf(date))).thenReturn(false);
        when(logRepo.existsByAdmissionIdAndChargeDate(12L, Date.valueOf(date))).thenReturn(true);
        when(bedRepo.findById(1L)).thenReturn(Optional.of(b1));
        when(bedRepo.findById(2L)).thenReturn(Optional.of(b2));
        when(wardRepo.findById(1L)).thenReturn(Optional.of(w1));
        when(logRepo.nextId()).thenReturn(501L);
        when(logRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<BedAutoChargeLog> posted = job.postDailyBedCharges(date);
        assertThat(posted).hasSize(1);
        assertThat(posted.get(0).getAdmissionId()).isEqualTo(10L);
        assertThat(posted.get(0).getDailyRate()).isEqualTo(new BigDecimal("3500.00"));
        verify(eventBus, times(1)).send(eq("ihms.ordering.events"), eq("100"), any());
    }
}
