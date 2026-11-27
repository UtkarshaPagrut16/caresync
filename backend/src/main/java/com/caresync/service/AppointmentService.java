package com.caresync.service;

import com.caresync.dto.AppointmentRequest;
import com.caresync.dto.AppointmentResponse;
import com.caresync.dto.DtoMapper;
import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.entity.Patient;
import com.caresync.exception.BusinessRuleException;
import com.caresync.exception.ConflictException;
import com.caresync.exception.ResourceNotFoundException;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.AppointmentSpecifications;
import com.caresync.repository.DoctorAvailabilityRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.repository.MedicalRecordRepository;
import com.caresync.repository.PatientRepository;
import com.caresync.security.CurrentUserService;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Appointment booking with full conflict checking.
 *
 * Booking rules (checked in this order):
 *  1. the patient exists                         -> 404
 *  2. the doctor exists                          -> 404
 *  3. the doctor is active                       -> 400
 *  4. the date/time is not in the past           -> 400
 *  5. the doctor works on that day of the week   -> 400
 *  6. the time is inside working hours and on a slot boundary (e.g. 09:00, 09:30) -> 400
 *  7. the doctor has no overlapping appointment  -> 409
 *  8. the patient has no overlapping appointment -> 409
 * CANCELLED appointments are ignored by checks 7 and 8, so a cancelled slot can be booked again.
 */
@Service
public class AppointmentService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    /** Which status changes are allowed. COMPLETED and CANCELLED are final. */
    private static final Map<AppointmentStatus, Set<AppointmentStatus>> ALLOWED_TRANSITIONS = Map.of(
            AppointmentStatus.SCHEDULED, Set.of(AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED,
                    AppointmentStatus.CANCELLED),
            AppointmentStatus.CONFIRMED, Set.of(AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED),
            AppointmentStatus.COMPLETED, Set.of(),
            AppointmentStatus.CANCELLED, Set.of());

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final CurrentUserService currentUserService;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointmentRepository, PatientRepository patientRepository,
                              DoctorRepository doctorRepository, DoctorAvailabilityRepository availabilityRepository,
                              MedicalRecordRepository medicalRecordRepository, CurrentUserService currentUserService,
                              Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.currentUserService = currentUserService;
        this.clock = clock;
    }

    @Transactional
    public AppointmentResponse book(AppointmentRequest request) {
        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", request.patientId()));
        Doctor doctor = doctorRepository.findByIdForUpdate(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", request.doctorId()));

        LocalTime start = request.startTime().withSecond(0).withNano(0);
        LocalTime end = validateSlot(patient, doctor, request.appointmentDate(), start, null);

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setStartTime(start);
        appointment.setEndTime(end);
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointment.setReason(InputNormalizer.trimToNull(request.reason()));
        return DtoMapper.toAppointmentResponse(appointmentRepository.save(appointment), false);
    }

    /** Move an appointment to another date/time (and optionally another doctor). Status returns to SCHEDULED. */
    @Transactional
    public AppointmentResponse reschedule(Long id, AppointmentRequest request) {
        Appointment appointment = getAppointment(id);
        if (appointment.getStatus().isFinal()) {
            throw new BusinessRuleException("A " + appointment.getStatus().name().toLowerCase()
                    + " appointment cannot be rescheduled. Book a new appointment instead.");
        }
        if (!appointment.getPatient().getId().equals(request.patientId())) {
            throw new BusinessRuleException("The patient of an appointment cannot be changed. "
                    + "Cancel it and book a new appointment for the other patient.");
        }
        Doctor doctor = doctorRepository.findByIdForUpdate(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", request.doctorId()));

        LocalTime start = request.startTime().withSecond(0).withNano(0);
        LocalTime end = validateSlot(appointment.getPatient(), doctor, request.appointmentDate(), start, id);

        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setStartTime(start);
        appointment.setEndTime(end);
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointment.setReason(InputNormalizer.trimToNull(request.reason()));
        return DtoMapper.toAppointmentResponse(appointment, false);
    }

    @Transactional
    public AppointmentResponse updateStatus(Long id, AppointmentStatus newStatus) {
        Appointment appointment = getAppointment(id);
        checkAccess(appointment);
        AppointmentStatus current = appointment.getStatus();

        if (currentUserService.isDoctor() && newStatus != AppointmentStatus.COMPLETED
                && newStatus != AppointmentStatus.CONFIRMED) {
            throw new AccessDeniedException("Doctors can only confirm or complete their appointments. "
                    + "Ask the reception to cancel.");
        }
        if (current == newStatus) {
            throw new BusinessRuleException("The appointment is already " + current.name().toLowerCase() + ".");
        }
        if (!ALLOWED_TRANSITIONS.get(current).contains(newStatus)) {
            throw new BusinessRuleException("Cannot change status from " + current + " to " + newStatus + ". "
                    + (current.isFinal() ? current + " is a final status." : ""));
        }
        if (newStatus == AppointmentStatus.COMPLETED && appointment.getAppointmentDate().isAfter(today())) {
            throw new BusinessRuleException("A future appointment cannot be marked as completed.");
        }
        appointment.setStatus(newStatus);
        return DtoMapper.toAppointmentResponse(appointment, medicalRecordRepository.existsByAppointmentId(id));
    }

    @Transactional
    public void delete(Long id) {
        Appointment appointment = getAppointment(id);
        if (medicalRecordRepository.existsByAppointmentId(id)) {
            throw new ConflictException("This appointment has a medical record and cannot be deleted. "
                    + "Medical history must be preserved.");
        }
        appointmentRepository.delete(appointment);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse findById(Long id) {
        Appointment appointment = getAppointment(id);
        checkAccess(appointment);
        return DtoMapper.toAppointmentResponse(appointment, medicalRecordRepository.existsByAppointmentId(id));
    }

    /**
     * Search with any combination of filters. Doctors automatically see only their own appointments.
     * recordPending=true returns past/today, non-cancelled appointments that still need a medical record.
     */
    @Transactional(readOnly = true)
    public List<AppointmentResponse> search(String query, LocalDate date, LocalDate from, LocalDate to,
                                            AppointmentStatus status, Long doctorId, Long patientId,
                                            boolean recordPending) {
        Specification<Appointment> spec = AppointmentSpecifications.all();

        if (currentUserService.isDoctor()) {
            spec = spec.and(AppointmentSpecifications.hasDoctor(currentUserService.requireDoctorId()));
        } else if (doctorId != null) {
            spec = spec.and(AppointmentSpecifications.hasDoctor(doctorId));
        }
        if (patientId != null) {
            spec = spec.and(AppointmentSpecifications.hasPatient(patientId));
        }
        if (date != null) {
            spec = spec.and(AppointmentSpecifications.onDate(date));
        }
        if (from != null) {
            spec = spec.and(AppointmentSpecifications.fromDate(from));
        }
        if (to != null) {
            spec = spec.and(AppointmentSpecifications.toDate(to));
        }
        if (status != null) {
            spec = spec.and(AppointmentSpecifications.hasStatus(status));
        }
        String text = InputNormalizer.trimToNull(query);
        if (text != null) {
            spec = spec.and(AppointmentSpecifications.matchesText(text));
        }
        if (recordPending) {
            spec = spec.and(AppointmentSpecifications.statusIn(
                            List.of(AppointmentStatus.SCHEDULED, AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED)))
                    .and(AppointmentSpecifications.toDate(today()))
                    .and(AppointmentSpecifications.withoutMedicalRecord());
        }

        Sort sort = Sort.by(Sort.Order.desc("appointmentDate"), Sort.Order.asc("startTime"));
        List<Appointment> appointments = appointmentRepository.findAll(spec, sort);
        return toResponses(appointments);
    }

    /** Converts a list, looking up "has a medical record?" for all of them in one query. */
    List<AppointmentResponse> toResponses(List<Appointment> appointments) {
        if (appointments.isEmpty()) {
            return List.of();
        }
        Set<Long> withRecords = new HashSet<>(medicalRecordRepository.findAppointmentIdsWithRecords(
                appointments.stream().map(Appointment::getId).toList()));
        return appointments.stream()
                .map(a -> DtoMapper.toAppointmentResponse(a, withRecords.contains(a.getId())))
                .toList();
    }

    /** Applies booking rules 3-8 and returns the calculated end time. */
    private LocalTime validateSlot(Patient patient, Doctor doctor, LocalDate date, LocalTime start, Long excludeId) {
        if (!doctor.isActive()) {
            throw new BusinessRuleException(doctor.getFullName() + " is currently inactive and cannot accept appointments.");
        }

        LocalDate today = today();
        if (date.isBefore(today)) {
            throw new BusinessRuleException("Appointment date cannot be in the past.");
        }
        if (date.equals(today) && !start.isAfter(LocalTime.now(clock))) {
            throw new BusinessRuleException("The time " + start.format(TIME)
                    + " has already passed today. Please choose a later slot.");
        }

        DoctorAvailability availability = availabilityRepository
                .findByDoctorIdAndDayOfWeek(doctor.getId(), date.getDayOfWeek())
                .filter(DoctorAvailability::isActive)
                .orElseThrow(() -> new BusinessRuleException(doctor.getFullName() + " does not work on "
                        + AvailabilityService.dayName(date.getDayOfWeek()) + "s. Please choose another date."));

        int duration = availability.getSlotDurationMinutes();
        LocalTime end = start.plusMinutes(duration);
        if (start.isBefore(availability.getStartTime()) || end.isAfter(availability.getEndTime())
                || !end.isAfter(start)) {
            throw new BusinessRuleException(doctor.getFullName() + " works from "
                    + availability.getStartTime().format(TIME) + " to " + availability.getEndTime().format(TIME)
                    + " on " + AvailabilityService.dayName(date.getDayOfWeek()) + "s. "
                    + start.format(TIME) + " is outside working hours.");
        }
        long minutesFromDayStart = Duration.between(availability.getStartTime(), start).toMinutes();
        if (minutesFromDayStart % duration != 0) {
            throw new BusinessRuleException("Appointments with " + doctor.getFullName() + " are " + duration
                    + " minutes long and start at fixed slots from " + availability.getStartTime().format(TIME)
                    + ". " + start.format(TIME) + " is not a valid slot start.");
        }

        List<Appointment> doctorConflicts = appointmentRepository.findDoctorConflicts(
                doctor.getId(), date, start, end, AppointmentStatus.CANCELLED, excludeId);
        if (!doctorConflicts.isEmpty()) {
            Appointment clash = doctorConflicts.get(0);
            throw new ConflictException(doctor.getFullName() + " already has an appointment from "
                    + clash.getStartTime().format(TIME) + " to " + clash.getEndTime().format(TIME) + " on "
                    + date.format(DATE) + ". Please choose another slot.");
        }

        List<Appointment> patientConflicts = appointmentRepository.findPatientConflicts(
                patient.getId(), date, start, end, AppointmentStatus.CANCELLED, excludeId);
        if (!patientConflicts.isEmpty()) {
            Appointment clash = patientConflicts.get(0);
            throw new ConflictException(patient.getFullName() + " already has an appointment with "
                    + clash.getDoctor().getFullName() + " from " + clash.getStartTime().format(TIME) + " to "
                    + clash.getEndTime().format(TIME) + " on " + date.format(DATE) + ".");
        }
        return end;
    }

    private void checkAccess(Appointment appointment) {
        if (currentUserService.isDoctor()
                && !appointment.getDoctor().getId().equals(currentUserService.requireDoctorId())) {
            throw new AccessDeniedException("You can only access your own appointments.");
        }
    }

    private Appointment getAppointment(Long id) {
        return appointmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Appointment", id));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
