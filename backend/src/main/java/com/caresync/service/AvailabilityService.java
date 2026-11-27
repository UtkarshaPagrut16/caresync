package com.caresync.service;

import com.caresync.dto.AvailabilityRequest;
import com.caresync.dto.AvailabilityResponse;
import com.caresync.dto.DoctorSlotsResponse;
import com.caresync.dto.DtoMapper;
import com.caresync.dto.TimeSlotResponse;
import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.exception.BusinessRuleException;
import com.caresync.exception.ConflictException;
import com.caresync.exception.ResourceNotFoundException;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.DoctorAvailabilityRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.security.CurrentUserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Weekly working schedule of each doctor, and the list of bookable slots for a date.
 * Example: Monday 09:00-12:00 with 30-minute slots gives 09:00, 09:30, ... 11:30.
 * The appointment module books only slots produced by these rules.
 */
@Service
public class AvailabilityService {

    private final DoctorAvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final CurrentUserService currentUserService;
    private final Clock clock;

    public AvailabilityService(DoctorAvailabilityRepository availabilityRepository, DoctorRepository doctorRepository,
                               AppointmentRepository appointmentRepository, CurrentUserService currentUserService,
                               Clock clock) {
        this.availabilityRepository = availabilityRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.currentUserService = currentUserService;
        this.clock = clock;
    }

    @Transactional
    public AvailabilityResponse create(AvailabilityRequest request) {
        Doctor doctor = getDoctor(request.doctorId());
        checkCanManage(doctor.getId());
        if (availabilityRepository.existsByDoctorIdAndDayOfWeek(doctor.getId(), request.dayOfWeek())) {
            throw new ConflictException(doctor.getFullName() + " already has a schedule for "
                    + dayName(request.dayOfWeek()) + ". Edit the existing schedule instead.");
        }
        DoctorAvailability availability = new DoctorAvailability();
        availability.setDoctor(doctor);
        apply(availability, request);
        return DtoMapper.toAvailabilityResponse(availabilityRepository.save(availability));
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> findByDoctor(Long doctorId) {
        getDoctor(doctorId);
        return availabilityRepository.findByDoctorId(doctorId).stream()
                .sorted(Comparator.comparing(DoctorAvailability::getDayOfWeek))
                .map(DtoMapper::toAvailabilityResponse)
                .toList();
    }

    @Transactional
    public AvailabilityResponse update(Long id, AvailabilityRequest request) {
        DoctorAvailability availability = getAvailability(id);
        Long doctorId = availability.getDoctor().getId();
        checkCanManage(doctorId);
        if (!doctorId.equals(request.doctorId())) {
            throw new BusinessRuleException("A schedule cannot be moved to another doctor. "
                    + "Create a new schedule for that doctor instead.");
        }
        if (availabilityRepository.existsByDoctorIdAndDayOfWeekAndIdNot(doctorId, request.dayOfWeek(), id)) {
            throw new ConflictException(availability.getDoctor().getFullName() + " already has a schedule for "
                    + dayName(request.dayOfWeek()) + ".");
        }
        apply(availability, request);
        return DtoMapper.toAvailabilityResponse(availability);
    }

    @Transactional
    public void delete(Long id) {
        DoctorAvailability availability = getAvailability(id);
        checkCanManage(availability.getDoctor().getId());
        availabilityRepository.delete(availability);
    }

    /**
     * Builds every slot of the doctor's working day on the given date.
     * Slots already taken by non-cancelled appointments are BOOKED, slots earlier than now are PAST.
     * excludeAppointmentId lets the reschedule screen show the appointment's own slot as free.
     */
    @Transactional(readOnly = true)
    public DoctorSlotsResponse getSlots(Long doctorId, LocalDate date, Long excludeAppointmentId) {
        Doctor doctor = getDoctor(doctorId);
        DayOfWeek day = date.getDayOfWeek();

        if (!doctor.isActive()) {
            return notWorking(doctor, date, doctor.getFullName() + " is currently inactive and not accepting appointments.");
        }
        DoctorAvailability availability = availabilityRepository.findByDoctorIdAndDayOfWeek(doctorId, day)
                .filter(DoctorAvailability::isActive)
                .orElse(null);
        if (availability == null) {
            return notWorking(doctor, date, doctor.getFullName() + " does not work on " + dayName(day) + "s.");
        }

        List<Appointment> booked = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusNot(doctorId, date, AppointmentStatus.CANCELLED)
                .stream()
                .filter(a -> excludeAppointmentId == null || !a.getId().equals(excludeAppointmentId))
                .toList();

        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock);
        int duration = availability.getSlotDurationMinutes();
        List<TimeSlotResponse> slots = new ArrayList<>();

        LocalTime slotStart = availability.getStartTime();
        while (true) {
            LocalTime slotEnd = slotStart.plusMinutes(duration);
            if (slotEnd.isAfter(availability.getEndTime()) || !slotEnd.isAfter(slotStart)) {
                break; // past the end of the working day (or wrapped past midnight)
            }
            final LocalTime start = slotStart;
            boolean isBooked = booked.stream()
                    .anyMatch(a -> a.getStartTime().isBefore(slotEnd) && a.getEndTime().isAfter(start));
            boolean isPast = date.isBefore(today) || (date.equals(today) && !start.isAfter(now));

            String status = isBooked ? "BOOKED" : isPast ? "PAST" : "AVAILABLE";
            slots.add(new TimeSlotResponse(start, slotEnd, "AVAILABLE".equals(status), status));
            slotStart = slotEnd;
        }

        long free = slots.stream().filter(TimeSlotResponse::available).count();
        String message = free == 0 ? "No free slots left on this date." : free + " slot(s) available.";
        return new DoctorSlotsResponse(doctor.getId(), doctor.getFullName(), date, day, true, message,
                availability.getStartTime(), availability.getEndTime(), duration, slots);
    }

    /** ADMIN can manage any schedule; a DOCTOR only their own. */
    private void checkCanManage(Long doctorId) {
        if (currentUserService.isDoctor() && !Objects.equals(currentUserService.requireDoctorId(), doctorId)) {
            throw new AccessDeniedException("Doctors can only manage their own availability.");
        }
    }

    private void apply(DoctorAvailability availability, AvailabilityRequest request) {
        // @ValidTimeRange already checked this; repeated here so the rule also holds for non-HTTP callers.
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BusinessRuleException("End time must be after start time.");
        }
        availability.setDayOfWeek(request.dayOfWeek());
        availability.setStartTime(request.startTime().withSecond(0).withNano(0));
        availability.setEndTime(request.endTime().withSecond(0).withNano(0));
        availability.setSlotDurationMinutes(request.slotDurationMinutes());
        availability.setActive(request.active() == null || request.active());
        if (DtoMapper.slotsPerDay(availability) < 1) {
            throw new BusinessRuleException("The working hours are shorter than one "
                    + request.slotDurationMinutes() + "-minute slot.");
        }
    }

    private DoctorSlotsResponse notWorking(Doctor doctor, LocalDate date, String message) {
        return new DoctorSlotsResponse(doctor.getId(), doctor.getFullName(), date, date.getDayOfWeek(), false,
                message, null, null, null, List.of());
    }

    private Doctor getDoctor(Long id) {
        return doctorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Doctor", id));
    }

    private DoctorAvailability getAvailability(Long id) {
        return availabilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Availability schedule", id));
    }

    static String dayName(DayOfWeek day) {
        String name = day.name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
