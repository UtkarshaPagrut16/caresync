package com.caresync.dto;

import com.caresync.entity.Appointment;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.entity.MedicalRecord;
import com.caresync.entity.Patient;
import com.caresync.entity.User;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Converts entities to response DTOs. Entities are never returned directly from the API,
 * so internal fields (like password hashes) can never leak and the JSON shape stays stable.
 */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserResponse toUserResponse(User user) {
        Doctor doctor = user.getDoctor();
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.isActive(), doctor != null ? doctor.getId() : null,
                doctor != null ? doctor.getFullName() : null, user.getCreatedAt());
    }

    public static PatientResponse toPatientResponse(Patient p, LocalDate today) {
        return new PatientResponse(p.getId(), p.getFullName(), p.getDateOfBirth(), p.calculateAge(today),
                p.getGender(), p.getPhone(), p.getEmail(), p.getAddress(), p.getBloodGroup(),
                p.getRegistrationDate());
    }

    public static DoctorResponse toDoctorResponse(Doctor d, boolean hasUserAccount) {
        List<DayOfWeek> days = d.getAvailabilities().stream()
                .filter(DoctorAvailability::isActive)
                .map(DoctorAvailability::getDayOfWeek)
                .sorted(Comparator.naturalOrder())
                .toList();
        return new DoctorResponse(d.getId(), d.getFullName(), d.getSpecialization(), d.getQualification(),
                d.getPhone(), d.getEmail(), d.getConsultationFee(), d.getExperienceYears(), d.isActive(),
                days, hasUserAccount);
    }

    public static AvailabilityResponse toAvailabilityResponse(DoctorAvailability a) {
        return new AvailabilityResponse(a.getId(), a.getDoctor().getId(), a.getDoctor().getFullName(),
                a.getDayOfWeek(), a.getStartTime(), a.getEndTime(), a.getSlotDurationMinutes(), a.isActive(),
                slotsPerDay(a));
    }

    public static int slotsPerDay(DoctorAvailability a) {
        long minutes = Duration.between(a.getStartTime(), a.getEndTime()).toMinutes();
        return a.getSlotDurationMinutes() > 0 ? (int) (minutes / a.getSlotDurationMinutes()) : 0;
    }

    public static AppointmentResponse toAppointmentResponse(Appointment a, boolean hasMedicalRecord) {
        Patient p = a.getPatient();
        Doctor d = a.getDoctor();
        return new AppointmentResponse(a.getId(), p.getId(), p.getFullName(), p.getPhone(), d.getId(),
                d.getFullName(), d.getSpecialization(), a.getAppointmentDate(), a.getStartTime(), a.getEndTime(),
                a.getStatus(), a.getReason(), hasMedicalRecord, a.getCreatedAt());
    }

    public static MedicalRecordResponse toMedicalRecordResponse(MedicalRecord r) {
        return new MedicalRecordResponse(r.getId(), r.getPatient().getId(), r.getPatient().getFullName(),
                r.getDoctor().getId(), r.getDoctor().getFullName(), r.getDoctor().getSpecialization(),
                r.getAppointment().getId(), r.getAppointment().getStartTime(), r.getVisitDate(), r.getSymptoms(),
                r.getDiagnosis(), r.getPrescription(), r.getDoctorNotes(), r.getCreatedAt(), r.getUpdatedAt());
    }
}
