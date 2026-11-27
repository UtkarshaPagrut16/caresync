package com.caresync.repository;

import com.caresync.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    List<Patient> findAllByOrderByFullNameAsc();

    /** Search by part of the name (case-insensitive) or part of the phone number. */
    @Query("""
            select p from Patient p
            where lower(p.fullName) like lower(concat('%', :query, '%'))
               or p.phone like concat('%', :query, '%')
            order by p.fullName asc
            """)
    List<Patient> search(@Param("query") String query);

    /** Patients who have at least one appointment with the given doctor (doctor's own patient list). */
    @Query("""
            select distinct a.patient from Appointment a
            where a.doctor.id = :doctorId
              and (lower(a.patient.fullName) like lower(concat('%', :query, '%'))
                   or a.patient.phone like concat('%', :query, '%'))
            """)
    List<Patient> searchForDoctor(@Param("doctorId") Long doctorId, @Param("query") String query);
}
