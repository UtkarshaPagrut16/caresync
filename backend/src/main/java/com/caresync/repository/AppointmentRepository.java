package com.caresync.repository;

import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    /**
     * Core conflict check for a doctor. Two time ranges overlap when
     * existing.start < new.end AND existing.end > new.start.
     * Appointments with the excluded status (CANCELLED) do not occupy the slot.
     * excludeId lets a reschedule ignore the appointment being moved.
     */
    @Query("""
            select a from Appointment a
            where a.doctor.id = :doctorId
              and a.appointmentDate = :date
              and a.status <> :ignoredStatus
              and a.startTime < :endTime
              and a.endTime > :startTime
              and (:excludeId is null or a.id <> :excludeId)
            """)
    List<Appointment> findDoctorConflicts(@Param("doctorId") Long doctorId,
                                          @Param("date") LocalDate date,
                                          @Param("startTime") LocalTime startTime,
                                          @Param("endTime") LocalTime endTime,
                                          @Param("ignoredStatus") AppointmentStatus ignoredStatus,
                                          @Param("excludeId") Long excludeId);

    /** Same overlap rule, but for one patient across all doctors. */
    @Query("""
            select a from Appointment a
            where a.patient.id = :patientId
              and a.appointmentDate = :date
              and a.status <> :ignoredStatus
              and a.startTime < :endTime
              and a.endTime > :startTime
              and (:excludeId is null or a.id <> :excludeId)
            """)
    List<Appointment> findPatientConflicts(@Param("patientId") Long patientId,
                                           @Param("date") LocalDate date,
                                           @Param("startTime") LocalTime startTime,
                                           @Param("endTime") LocalTime endTime,
                                           @Param("ignoredStatus") AppointmentStatus ignoredStatus,
                                           @Param("excludeId") Long excludeId);

    List<Appointment> findByDoctorIdAndAppointmentDateAndStatusNot(Long doctorId, LocalDate date,
                                                                    AppointmentStatus status);

    List<Appointment> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(Long patientId);

    boolean existsByPatientId(Long patientId);

    boolean existsByDoctorId(Long doctorId);

    boolean existsByPatientIdAndDoctorId(Long patientId, Long doctorId);

    long countByDoctorIdAndAppointmentDateAndStatusNot(Long doctorId, LocalDate date, AppointmentStatus status);

    @Query("select count(distinct a.patient.id) from Appointment a where a.doctor.id = :doctorId")
    long countDistinctPatientsByDoctorId(@Param("doctorId") Long doctorId);

    @Query("select a from Appointment a order by a.createdAt desc")
    List<Appointment> findRecent(Pageable pageable);

    @Query("select a from Appointment a where a.doctor.id = :doctorId order by a.createdAt desc")
    List<Appointment> findRecentForDoctor(@Param("doctorId") Long doctorId, Pageable pageable);
}
