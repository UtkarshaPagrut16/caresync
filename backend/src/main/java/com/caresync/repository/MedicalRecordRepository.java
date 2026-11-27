package com.caresync.repository;

import com.caresync.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    List<MedicalRecord> findByPatientIdOrderByVisitDateDescIdDesc(Long patientId);

    boolean existsByAppointmentId(Long appointmentId);

    Optional<MedicalRecord> findByAppointmentId(Long appointmentId);

    boolean existsByPatientId(Long patientId);

    boolean existsByDoctorId(Long doctorId);

    /** Which of these appointments already have a record? (avoids one query per appointment) */
    @Query("select r.appointment.id from MedicalRecord r where r.appointment.id in :appointmentIds")
    List<Long> findAppointmentIdsWithRecords(@Param("appointmentIds") Collection<Long> appointmentIds);

    @Query("""
            select r from MedicalRecord r
            where (:doctorId is null or r.doctor.id = :doctorId)
              and (:query is null
                   or lower(r.patient.fullName) like lower(concat('%', :query, '%'))
                   or lower(r.diagnosis) like lower(concat('%', :query, '%'))
                   or r.patient.phone like concat('%', :query, '%'))
            order by r.visitDate desc, r.id desc
            """)
    List<MedicalRecord> search(@Param("doctorId") Long doctorId, @Param("query") String query);
}
