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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Port of legacy ApplicationJobs.bedAutoChargesJob (CIMS_JOBSCHEDULING parity):
 * Runs daily after hospital checkout time, finds all active bedded admissions in
 * census-counted wards/beds (isnoncensus=false, ward.iscensus=true), deduplicates
 * per (admissionId, chargeDate), and publishes an OrderInitiated event onto
 * ihms.ordering.events so billing-service creates the daily IPD bed charge.
 */
@Component
public class BedAutoChargeJob {

    private static final Logger log = LoggerFactory.getLogger(BedAutoChargeJob.class);
    private static final long BED_CHARGE_SERVICE_ID = 90001L;

    private final AdmissionRepository admissionRepo;
    private final BedRepository bedRepo;
    private final WardRepository wardRepo;
    private final BedAutoChargeLogRepository logRepo;
    private final PgEventBus eventBus;
    private final boolean enabled;
    private final String orderingTopic;

    public BedAutoChargeJob(
            AdmissionRepository admissionRepo,
            BedRepository bedRepo,
            WardRepository wardRepo,
            BedAutoChargeLogRepository logRepo,
            PgEventBus eventBus,
            @Value("${app.jobs.bed-auto-charge.enabled:true}") boolean enabled,
            @Value("${app.eventbus.topic.ordering-events:ihms.ordering.events}") String orderingTopic) {
        this.admissionRepo = admissionRepo;
        this.bedRepo = bedRepo;
        this.wardRepo = wardRepo;
        this.logRepo = logRepo;
        this.eventBus = eventBus;
        this.enabled = enabled;
        this.orderingTopic = orderingTopic;
    }

    @Scheduled(cron = "${app.jobs.bed-auto-charge.cron:0 5 12 * * *}",
               zone = "${app.jobs.bed-auto-charge.zone:Asia/Kolkata}")
    public void scheduledRun() {
        if (!enabled) return;
        List<BedAutoChargeLog> posted = postDailyBedCharges(LocalDate.now());
        if (!posted.isEmpty()) {
            log.info("Bed auto-charge job posted {} daily bed charge(s) for {}", posted.size(), LocalDate.now());
        }
    }

    @Transactional
    public List<BedAutoChargeLog> postDailyBedCharges(LocalDate chargeDate) {
        LocalDate targetDate = chargeDate != null ? chargeDate : LocalDate.now();
        Date sqlDate = Date.valueOf(targetDate);
        List<Admission> active = admissionRepo.search(null, true);
        List<BedAutoChargeLog> created = new ArrayList<>();

        for (Admission adm : active) {
            if (adm.getBedId() == null) continue; // interim/unbedded admissions are not bed-charged
            if (logRepo.existsByAdmissionIdAndChargeDate(adm.getAdmissionId(), sqlDate)) continue;

            Bed bed = bedRepo.findById(adm.getBedId()).orElse(null);
            if (bed == null || Boolean.TRUE.equals(bed.getIsnoncensus())) continue;

            Ward ward = adm.getWardId() != null ? wardRepo.findById(adm.getWardId()).orElse(null) : null;
            if (ward != null && Boolean.FALSE.equals(ward.getIscensus())) continue;

            BigDecimal rate = defaultRateForCategory(bed.getCategory());
            String eventId = "bedchg-" + adm.getAdmissionId() + "-" + targetDate;

            BedAutoChargeLog entry = new BedAutoChargeLog();
            entry.setId(logRepo.nextId());
            entry.setAdmissionId(adm.getAdmissionId());
            entry.setPatientId(adm.getPatientId());
            entry.setBedId(bed.getBedId());
            entry.setWardId(adm.getWardId() != null ? adm.getWardId() : bed.getWardId());
            entry.setChargeDate(sqlDate);
            entry.setBedCategory(bed.getCategory());
            entry.setDailyRate(rate);
            entry.setEventId(eventId);
            entry.setChargedAt(Timestamp.from(Instant.now()));
            logRepo.save(entry);

            emitBedChargeEvent(entry, bed, targetDate);
            created.add(entry);
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<BedAutoChargeLog> historyForDate(LocalDate date) {
        return logRepo.findByChargeDateOrderByIdDesc(Date.valueOf(date != null ? date : LocalDate.now()));
    }

    private void emitBedChargeEvent(BedAutoChargeLog entry, Bed bed, LocalDate date) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("itemType", "NURSING");
        line.put("itemId", BED_CHARGE_SERVICE_ID);
        line.put("serviceName", "Daily Bed Charge (" + (bed.getCategory() != null ? bed.getCategory() : "GENERAL")
                + " - " + bed.getBedNo() + " on " + date + ")");
        line.put("rate", entry.getDailyRate());
        line.put("qty", 1);
        line.put("doctorSharePercent", BigDecimal.ZERO);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", entry.getId());
        payload.put("patientId", entry.getPatientId());
        payload.put("admissionId", entry.getAdmissionId());
        payload.put("prescriberId", 1L);
        payload.put("concessionPercent", BigDecimal.ZERO);
        payload.put("items", List.of(line));

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", entry.getEventId());
        envelope.put("eventType", "OrderInitiated");
        envelope.put("version", 1);
        envelope.put("occurredAt", Instant.now().toString());
        envelope.put("producerService", "adt-service");
        envelope.put("entityId", String.valueOf(entry.getAdmissionId()));
        envelope.put("partitionKey", String.valueOf(entry.getPatientId()));
        envelope.put("idempotencyKey", entry.getEventId());
        envelope.put("payload", payload);

        eventBus.send(orderingTopic, String.valueOf(entry.getPatientId()), envelope);
    }

    static BigDecimal defaultRateForCategory(String category) {
        if (category == null || category.isBlank()) return new BigDecimal("500.00");
        return switch (category.trim().toUpperCase(Locale.ROOT)) {
            case "ICU", "NICU", "PICU", "CCU" -> new BigDecimal("3500.00");
            case "DELUXE", "SUITE" -> new BigDecimal("2500.00");
            case "PRIVATE" -> new BigDecimal("1500.00");
            case "SEMI_PRIVATE", "SEMI-PRIVATE" -> new BigDecimal("1000.00");
            default -> new BigDecimal("500.00");
        };
    }
}
