package com.caresync.service;

import com.caresync.dto.AppointmentResponse;
import com.caresync.dto.DashboardStatsResponse;
import com.caresync.dto.DashboardStatsResponse.DailyCount;
import com.caresync.dto.DashboardStatsResponse.DoctorAvailabilitySummary;
import com.caresync.dto.DtoMapper;
import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.AppointmentSpecifications;
import com.caresync.repository.DoctorAvailabilityRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.repository.PatientRepository;
import com.caresync.security.CurrentUserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every number on the dashboard is counted from the database when the page loads.
 * Admin and receptionist see clinic-wide numbers; a doctor sees only their own.
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final int RECENT_LIMIT = 8;

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final AppointmentService appointmentService;
    private final CurrentUserService currentUserService;
    private final Clock clock;

    public DashboardService(AppointmentRepository appointmentRepository, PatientRepository patientRepository,
                            DoctorRepository doctorRepository, DoctorAvailabilityRepository availabilityRepository,
                            AppointmentService appointmentService, CurrentUserService currentUserService,
                            Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.appointmentService = appointmentService;
        this.currentUserService = currentUserService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats() {
        LocalDate today = LocalDate.now(clock);
        Long doctorId = currentUserService.isDoctor() ? currentUserService.requireDoctorId() : null;
        Specification<Appointment> scope = doctorId == null
                ? AppointmentSpecifications.all()
                : AppointmentSpecifications.hasDoctor(doctorId);

        long totalPatients = doctorId == null
                ? patientRepository.count()
                : appointmentRepository.countDistinctPatientsByDoctorId(doctorId);

        long todayCount = appointmentRepository.count(scope.and(AppointmentSpecifications.onDate(today))
                .and(AppointmentSpecifications.statusIn(List.of(AppointmentStatus.SCHEDULED,
                        AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED))));
        long upcoming = appointmentRepository.count(scope.and(AppointmentSpecifications.afterDate(today))
                .and(AppointmentSpecifications.statusIn(List.of(AppointmentStatus.SCHEDULED,
                        AppointmentStatus.CONFIRMED))));

        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (AppointmentStatus status : AppointmentStatus.values()) {
            breakdown.put(status.name(),
                    appointmentRepository.count(scope.and(AppointmentSpecifications.hasStatus(status))));
        }

        List<DailyCount> nextSevenDays = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = today.plusDays(i);
            long count = appointmentRepository.count(scope.and(AppointmentSpecifications.onDate(day))
                    .and(AppointmentSpecifications.statusIn(List.of(AppointmentStatus.SCHEDULED,
                            AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED))));
            nextSevenDays.add(new DailyCount(day, count));
        }

        List<Doctor> doctors = doctorId == null
                ? doctorRepository.findAllByOrderByFullNameAsc()
                : doctorRepository.findById(doctorId).map(List::of).orElse(List.of());
        List<DoctorAvailabilitySummary> availability = doctors.stream()
                .map(d -> summarize(d, today))
                .toList();

        return new DashboardStatsResponse(
                doctorId == null ? "CLINIC" : "DOCTOR",
                totalPatients,
                doctorRepository.count(),
                doctorRepository.countByActiveTrue(),
                todayCount,
                upcoming,
                breakdown.get(AppointmentStatus.SCHEDULED.name()),
                breakdown.get(AppointmentStatus.CONFIRMED.name()),
                breakdown.get(AppointmentStatus.COMPLETED.name()),
                breakdown.get(AppointmentStatus.CANCELLED.name()),
                breakdown,
                nextSevenDays,
                availability);
    }

    /** The most recently booked appointments. */
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getRecentAppointments() {
        PageRequest limit = PageRequest.of(0, RECENT_LIMIT);
        List<Appointment> recent = currentUserService.isDoctor()
                ? appointmentRepository.findRecentForDoctor(currentUserService.requireDoctorId(), limit)
                : appointmentRepository.findRecent(limit);
        return appointmentService.toResponses(recent);
    }

    private DoctorAvailabilitySummary summarize(Doctor doctor, LocalDate today) {
        DoctorAvailability todaySchedule = availabilityRepository
                .findByDoctorIdAndDayOfWeek(doctor.getId(), today.getDayOfWeek())
                .filter(DoctorAvailability::isActive)
                .orElse(null);
        boolean working = doctor.isActive() && todaySchedule != null;
        long booked = appointmentRepository.countByDoctorIdAndAppointmentDateAndStatusNot(
                doctor.getId(), today, AppointmentStatus.CANCELLED);
        String hours = working
                ? todaySchedule.getStartTime().format(TIME) + " - " + todaySchedule.getEndTime().format(TIME)
                : null;
        int totalSlots = working ? DtoMapper.slotsPerDay(todaySchedule) : 0;
        return new DoctorAvailabilitySummary(doctor.getId(), doctor.getFullName(), doctor.getSpecialization(),
                doctor.isActive(), working, hours, booked, totalSlots);
    }
}
