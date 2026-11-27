package com.caresync.service;

import com.caresync.dto.AppointmentRequest;
import com.caresync.dto.AppointmentResponse;
import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.entity.Gender;
import com.caresync.entity.Patient;
import com.caresync.exception.BusinessRuleException;
import com.caresync.exception.ConflictException;
import com.caresync.exception.ResourceNotFoundException;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.DoctorAvailabilityRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.repository.MedicalRecordRepository;
import com.caresync.repository.PatientRepository;
import com.caresync.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests of the booking rules. Repositories are mocked with Mockito and the clock is fixed at
 * Monday 23 Nov 2026, 10:00, so every date rule is deterministic.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppointmentServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 23);           // Monday
    private static final LocalDate NEXT_MONDAY = LocalDate.of(2026, 11, 30);

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private DoctorAvailabilityRepository availabilityRepository;
    @Mock private MedicalRecordRepository medicalRecordRepository;
    @Mock private CurrentUserService currentUserService;

    private AppointmentService service;
    private Patient patient;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(LocalDateTime.of(TODAY, LocalTime.of(10, 0)).atZone(ZONE).toInstant(), ZONE);
        service = new AppointmentService(appointmentRepository, patientRepository, doctorRepository,
                availabilityRepository, medicalRecordRepository, currentUserService, clock);

        patient = new Patient();
        patient.setId(1L);
        patient.setFullName("Ravi Kumar");
        patient.setGender(Gender.MALE);
        patient.setDateOfBirth(LocalDate.of(1990, 1, 1));
        patient.setPhone("9123456780");

        doctor = new Doctor();
        doctor.setId(10L);
        doctor.setFullName("Dr. Arjun Mehta");
        doctor.setSpecialization("General Medicine");
        doctor.setConsultationFee(new BigDecimal("500"));
        doctor.setActive(true);

        DoctorAvailability monday = new DoctorAvailability();
        monday.setDoctor(doctor);
        monday.setDayOfWeek(DayOfWeek.MONDAY);
        monday.setStartTime(LocalTime.of(9, 0));
        monday.setEndTime(LocalTime.of(17, 0));
        monday.setSlotDurationMinutes(30);
        monday.setActive(true);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(doctorRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndDayOfWeek(10L, DayOfWeek.MONDAY)).thenReturn(Optional.of(monday));
        when(availabilityRepository.findByDoctorIdAndDayOfWeek(10L, DayOfWeek.TUESDAY)).thenReturn(Optional.empty());
        when(appointmentRepository.findDoctorConflicts(any(), any(), any(), any(), any(), any())).thenReturn(List.of());
        when(appointmentRepository.findPatientConflicts(any(), any(), any(), any(), any(), any())).thenReturn(List.of());
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId(100L);
            return a;
        });
        when(currentUserService.isDoctor()).thenReturn(false);
    }

    private AppointmentRequest request(LocalDate date, LocalTime time) {
        return new AppointmentRequest(1L, 10L, date, time, "Check-up");
    }

    @Test
    void bookValidSlotCalculatesEndTimeAndIsScheduled() {
        AppointmentResponse response = service.book(request(NEXT_MONDAY, LocalTime.of(10, 30)));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.startTime()).isEqualTo(LocalTime.of(10, 30));
        assertThat(response.endTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(response.status()).isEqualTo(AppointmentStatus.SCHEDULED);
        verify(appointmentRepository).findDoctorConflicts(eq(10L), eq(NEXT_MONDAY), eq(LocalTime.of(10, 30)),
                eq(LocalTime.of(11, 0)), eq(AppointmentStatus.CANCELLED), isNull());
    }

    @Test
    void rejectsPastDate() {
        assertThatThrownBy(() -> service.book(request(TODAY.minusDays(7), LocalTime.of(10, 0))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("past");
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rejectsTimeThatAlreadyPassedToday() {
        assertThatThrownBy(() -> service.book(request(TODAY, LocalTime.of(9, 30))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already passed");
    }

    @Test
    void acceptsLaterSlotToday() {
        AppointmentResponse response = service.book(request(TODAY, LocalTime.of(11, 0)));
        assertThat(response.endTime()).isEqualTo(LocalTime.of(11, 30));
    }

    @Test
    void rejectsInactiveDoctor() {
        doctor.setActive(false);
        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY, LocalTime.of(10, 0))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("inactive");
    }

    @Test
    void rejectsDayDoctorDoesNotWork() {
        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY.plusDays(1), LocalTime.of(10, 0))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not work on Tuesdays");
    }

    @Test
    void rejectsTimeOutsideWorkingHours() {
        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY, LocalTime.of(16, 45))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("outside working hours");
        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY, LocalTime.of(8, 30))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsTimeNotOnSlotBoundary() {
        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY, LocalTime.of(10, 15))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not a valid slot start");
    }

    @Test
    void rejectsOverlappingAppointmentForDoctor() {
        Appointment existing = existingAppointment(LocalTime.of(10, 0), LocalTime.of(10, 30));
        when(appointmentRepository.findDoctorConflicts(eq(10L), eq(NEXT_MONDAY), any(), any(), any(), any()))
                .thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY, LocalTime.of(10, 0))))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Dr. Arjun Mehta already has an appointment from 10:00 to 10:30");
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateBookingForSamePatient() {
        Appointment existing = existingAppointment(LocalTime.of(10, 0), LocalTime.of(10, 30));
        when(appointmentRepository.findPatientConflicts(eq(1L), eq(NEXT_MONDAY), any(), any(), any(), any()))
                .thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY, LocalTime.of(10, 0))))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Ravi Kumar already has an appointment");
    }

    @Test
    void rejectsUnknownPatient() {
        when(patientRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.book(request(NEXT_MONDAY, LocalTime.of(10, 0))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient not found");
    }

    @Test
    void completedAppointmentCannotChangeStatus() {
        Appointment completed = existingAppointment(LocalTime.of(10, 0), LocalTime.of(10, 30));
        completed.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(completed));

        assertThatThrownBy(() -> service.updateStatus(5L, AppointmentStatus.CANCELLED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("final status");
    }

    @Test
    void futureAppointmentCannotBeCompleted() {
        Appointment future = existingAppointment(LocalTime.of(10, 0), LocalTime.of(10, 30));
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(future));

        assertThatThrownBy(() -> service.updateStatus(5L, AppointmentStatus.COMPLETED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("future");
    }

    @Test
    void scheduledAppointmentCanBeCancelled() {
        Appointment scheduled = existingAppointment(LocalTime.of(10, 0), LocalTime.of(10, 30));
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(scheduled));

        AppointmentResponse response = service.updateStatus(5L, AppointmentStatus.CANCELLED);
        assertThat(response.status()).isEqualTo(AppointmentStatus.CANCELLED);
    }

    @Test
    void rescheduleIgnoresTheAppointmentBeingMoved() {
        Appointment scheduled = existingAppointment(LocalTime.of(10, 0), LocalTime.of(10, 30));
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(scheduled));

        AppointmentResponse response = service.reschedule(5L, request(NEXT_MONDAY, LocalTime.of(14, 0)));

        assertThat(response.startTime()).isEqualTo(LocalTime.of(14, 0));
        verify(appointmentRepository).findDoctorConflicts(eq(10L), eq(NEXT_MONDAY), eq(LocalTime.of(14, 0)),
                eq(LocalTime.of(14, 30)), eq(AppointmentStatus.CANCELLED), eq(5L));
    }

    private Appointment existingAppointment(LocalTime start, LocalTime end) {
        Appointment a = new Appointment();
        a.setId(5L);
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setAppointmentDate(NEXT_MONDAY);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setStatus(AppointmentStatus.SCHEDULED);
        return a;
    }
}
