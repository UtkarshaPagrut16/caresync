package com.caresync.repository;

import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.MedicalRecord;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.Collection;

/**
 * Reusable building blocks for appointment searches. The service combines only the
 * filters the user actually selected, e.g. doctor + date + status.
 */
public final class AppointmentSpecifications {

    private AppointmentSpecifications() {
    }

    public static Specification<Appointment> all() {
        return (root, query, cb) -> cb.conjunction();
    }

    public static Specification<Appointment> hasDoctor(Long doctorId) {
        return (root, query, cb) -> cb.equal(root.get("doctor").get("id"), doctorId);
    }

    public static Specification<Appointment> hasPatient(Long patientId) {
        return (root, query, cb) -> cb.equal(root.get("patient").get("id"), patientId);
    }

    public static Specification<Appointment> onDate(LocalDate date) {
        return (root, query, cb) -> cb.equal(root.get("appointmentDate"), date);
    }

    public static Specification<Appointment> fromDate(LocalDate date) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("appointmentDate"), date);
    }

    public static Specification<Appointment> afterDate(LocalDate date) {
        return (root, query, cb) -> cb.greaterThan(root.get("appointmentDate"), date);
    }

    public static Specification<Appointment> toDate(LocalDate date) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("appointmentDate"), date);
    }

    public static Specification<Appointment> hasStatus(AppointmentStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Appointment> statusIn(Collection<AppointmentStatus> statuses) {
        return (root, query, cb) -> root.get("status").in(statuses);
    }

    /** Patient name, patient phone or doctor name contains the text. */
    public static Specification<Appointment> matchesText(String text) {
        return (root, query, cb) -> {
            String like = "%" + text.toLowerCase() + "%";
            Join<Object, Object> patient = root.join("patient");
            Join<Object, Object> doctor = root.join("doctor");
            return cb.or(
                    cb.like(cb.lower(patient.get("fullName")), like),
                    cb.like(patient.get("phone"), "%" + text + "%"),
                    cb.like(cb.lower(doctor.get("fullName")), like));
        };
    }

    /** Appointments that do not yet have a medical record. */
    public static Specification<Appointment> withoutMedicalRecord() {
        return (root, query, cb) -> {
            Subquery<Long> sub = query.subquery(Long.class);
            var record = sub.from(MedicalRecord.class);
            sub.select(record.get("appointment").get("id"))
                    .where(cb.equal(record.get("appointment").get("id"), root.get("id")));
            return cb.not(cb.exists(sub));
        };
    }
}
