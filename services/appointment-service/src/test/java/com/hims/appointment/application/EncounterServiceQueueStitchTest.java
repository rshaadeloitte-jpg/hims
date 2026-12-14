package com.hims.appointment.application;

import com.hims.appointment.domain.model.Appointment;
import com.hims.appointment.domain.model.AppointmentStatus;
import com.hims.appointment.domain.model.Encounter;
import com.hims.appointment.domain.repository.AppointmentRepository;
import com.hims.appointment.domain.repository.EncounterRepository;
import com.hims.appointment.infrastructure.outbox.OutboxService;
import com.hims.appointment.infrastructure.persistence.DailyCounterDao;
import com.hims.appointment.infrastructure.persistence.SequenceGateway;
import com.hims.queue.application.QueueService;
import com.hims.queue.domain.model.QueueToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Appointment/walk-in -> doctor cabin queue stitch (legacy
 * saveAppointmentPatientToDoctorQueue / savePatientToDoctorQueue):
 * check-in and walk-in create the encounter AND a WAITING cabin token;
 * completing the consultation completes the token.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EncounterServiceQueueStitchTest {

    @Mock private EncounterRepository encounters;
    @Mock private AppointmentRepository appointments;
    @Mock private OutboxService outbox;
    @Mock private SequenceGateway sequences;
    @Mock private DailyCounterDao dailyCounter;
    @Mock private QueueService queueService;

    private EncounterService service;
    private final AtomicLong ids = new AtomicLong(100);

    @BeforeEach
    void setUp() {
        service = new EncounterService(encounters, appointments, outbox, sequences, dailyCounter, queueService);
        when(sequences.next(any())).thenAnswer(inv -> ids.incrementAndGet());
        when(dailyCounter.nextEncounterNo(any(LocalDate.class), any())).thenReturn(7);
        when(encounters.save(any(Encounter.class))).thenAnswer(inv -> inv.getArgument(0));
        when(appointments.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));
        QueueToken token = new QueueToken();
        token.setId(55L);
        token.setTokenNo(12L);
        when(queueService.ensureTokenForVisit(any(), any(), any(), any(), any(), any(), any(),
                org.mockito.ArgumentMatchers.anyShort()))
                .thenReturn(token);
    }

    private Appointment appointment(short status, String visitType) {
        Appointment a = new Appointment();
        a.setId(7L);
        a.setPatientId(501L);
        a.setDoctorId(11L);
        a.setDepartmentId(5L);
        a.setUnitId(1L);
        a.setScheduleId(3L);
        a.setApptDate(LocalDate.now());
        a.setApptStatus(status);
        a.setTokenNo(4);
        a.setCabin("Cabin 3A");
        a.setVisitType(visitType);
        a.setStatus(true);
        return a;
    }

    @Test
    void checkIn_queuesPatientInCabin() {
        when(appointments.findById(7L)).thenReturn(Optional.of(appointment(AppointmentStatus.BOOKED.code(), "APPOINTMENT")));

        Encounter e = service.checkIn(7L);

        verify(queueService).ensureTokenForVisit(
                eq(501L), eq(11L), eq(5L), eq(1L), eq("Cabin 3A"), eq(7L), eq(e.getId()),
                eq(QueueToken.PRIORITY_NORMAL));
        assertThat(e.getTokenNo()).isEqualTo(4);   // booked token kept on the encounter
    }

    @Test
    void createWalkinEncounter_queuesWithEncounterTokenAsQueueNumber() {
        Appointment a = appointment(AppointmentStatus.CHECKED_IN.code(), "WALK_IN");

        Encounter e = service.createWalkinEncounter(a);

        verify(queueService).ensureTokenForVisit(
                eq(501L), eq(11L), eq(5L), eq(1L), eq("Cabin 3A"), eq(7L), eq(e.getId()),
                eq(QueueToken.PRIORITY_NORMAL));
        assertThat(a.getEncounterId()).isEqualTo(e.getId());
        assertThat(a.getTokenNo()).isEqualTo(12);          // daily queue number on the slip
        assertThat(e.getTokenNo()).isEqualTo(12);
    }

    @Test
    void createWalkinEncounter_emergencyGetsEmergencyPriority() {
        Appointment a = appointment(AppointmentStatus.CHECKED_IN.code(), "EMERGENCY");
        service.createWalkinEncounter(a);
        verify(queueService).ensureTokenForVisit(any(), any(), any(), any(), any(), any(), any(),
                eq(QueueToken.PRIORITY_EMERGENCY));
    }

    @Test
    void completeEncounter_completesCabinToken() {
        Appointment a = appointment(AppointmentStatus.CHECKED_IN.code(), "WALK_IN");
        a.setEncounterId(88L);
        Encounter e = new Encounter();
        e.setId(88L);
        e.setAppointmentId(7L);
        e.setEncounterDate(LocalDate.now());
        e.setEncounterNo(3);
        e.setStatus(true);
        when(appointments.findById(7L)).thenReturn(Optional.of(a));
        when(encounters.findByAppointmentId(7L)).thenReturn(List.of(e));

        service.completeEncounter(7L);

        verify(queueService).closeTokenForEncounter(88L, QueueToken.COMPLETED);
    }

    @Test
    void markQueueNoShow_delegatesToQueueService() {
        service.markQueueNoShowForAppointment(7L);
        verify(queueService).closeTokenForAppointment(7L, QueueToken.NO_SHOW);
    }
}
