package com.caresync.service;

import com.caresync.dto.AvailabilityRequest;
import com.caresync.dto.DoctorSlotsResponse;
import com.caresync.dto.TimeSlotResponse;
import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.exception.ConflictException;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.DoctorAvailabilityRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AvailabilityServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    @Mock private DoctorAvailabilityRepository availabilityRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private CurrentUserService currentUserService;

    private AvailabilityService service;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        // "now" = Monday 30 Nov 2026, 09:10
        Clock clock = Clock.fixed(LocalDateTime.of(MONDAY, LocalTime.of(9, 10)).atZone(ZONE).toInstant(), ZONE);
        service = new AvailabilityService(availabilityRepository, doctorRepository, appointmentRepository,
                currentUserService, clock);

        doctor = new Doctor();
        doctor.setId(10L);
        doctor.setFullName("Dr. Arjun Mehta");
        doctor.setActive(true);

        DoctorAvailability monday = new DoctorAvailability();
        monday.setId(1L);
        monday.setDoctor(doctor);
        monday.setDayOfWeek(DayOfWeek.MONDAY);
        monday.setStartTime(LocalTime.of(9, 0));
        monday.setEndTime(LocalTime.of(11, 0));
        monday.setSlotDurationMinutes(30);
        monday.setActive(true);

        when(doctorRepository.findById(10L)).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndDayOfWeek(10L, DayOfWeek.MONDAY)).thenReturn(Optional.of(monday));
        when(availabilityRepository.findByDoctorIdAndDayOfWeek(10L, DayOfWeek.SUNDAY)).thenReturn(Optional.empty());
        when(currentUserService.isDoctor()).thenReturn(false);
    }

    @Test
    void slotsAreMarkedPastBookedAndAvailable() {
        Appointment booked = new Appointment();
        booked.setId(50L);
        booked.setStartTime(LocalTime.of(9, 30));
        booked.setEndTime(LocalTime.of(10, 0));
        booked.setStatus(AppointmentStatus.SCHEDULED);
        when(appointmentRepository.findByDoctorIdAndAppointmentDateAndStatusNot(10L, MONDAY, AppointmentStatus.CANCELLED))
                .thenReturn(List.of(booked));

        DoctorSlotsResponse slots = service.getSlots(10L, MONDAY, null);

        assertThat(slots.working()).isTrue();
        assertThat(slots.slots()).extracting(TimeSlotResponse::status)
                .containsExactly("PAST", "BOOKED", "AVAILABLE", "AVAILABLE");
        assertThat(slots.slots()).extracting(TimeSlotResponse::startTime)
                .containsExactly(LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30));
    }

    @Test
    void reschedulingShowsOwnSlotAsFree() {
        Appointment own = new Appointment();
        own.setId(50L);
        own.setStartTime(LocalTime.of(9, 30));
        own.setEndTime(LocalTime.of(10, 0));
        when(appointmentRepository.findByDoctorIdAndAppointmentDateAndStatusNot(10L, MONDAY, AppointmentStatus.CANCELLED))
                .thenReturn(List.of(own));

        DoctorSlotsResponse slots = service.getSlots(10L, MONDAY, 50L);
        assertThat(slots.slots().get(1).status()).isEqualTo("AVAILABLE");
    }

    @Test
    void nonWorkingDayHasNoSlots() {
        DoctorSlotsResponse slots = service.getSlots(10L, MONDAY.minusDays(1), null);
        assertThat(slots.working()).isFalse();
        assertThat(slots.slots()).isEmpty();
        assertThat(slots.message()).contains("does not work on Sundays");
    }

    @Test
    void inactiveDoctorHasNoSlots() {
        doctor.setActive(false);
        DoctorSlotsResponse slots = service.getSlots(10L, MONDAY, null);
        assertThat(slots.working()).isFalse();
        assertThat(slots.message()).contains("inactive");
    }

    @Test
    void duplicateDayIsRejected() {
        when(availabilityRepository.existsByDoctorIdAndDayOfWeek(10L, DayOfWeek.MONDAY)).thenReturn(true);
        AvailabilityRequest request = new AvailabilityRequest(10L, DayOfWeek.MONDAY,
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30, true);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already has a schedule for Monday");
    }

    @Test
    void doctorCannotManageAnotherDoctorsSchedule() {
        when(currentUserService.isDoctor()).thenReturn(true);
        when(currentUserService.requireDoctorId()).thenReturn(99L);
        AvailabilityRequest request = new AvailabilityRequest(10L, DayOfWeek.TUESDAY,
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30, true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(AccessDeniedException.class);
    }
}
