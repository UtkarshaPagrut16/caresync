package com.caresync.repository;

import com.caresync.entity.Doctor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    long countByActiveTrue();

    List<Doctor> findAllByOrderByFullNameAsc();

    List<Doctor> findByActiveTrueOrderByFullNameAsc();

    /**
     * Loads the doctor with a database row lock (SELECT ... FOR UPDATE).
     * Two receptionists booking the same doctor at the same moment are processed one
     * after the other, so the conflict check cannot be bypassed by a race condition.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Doctor d where d.id = :id")
    Optional<Doctor> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select d from Doctor d
            where (:query is null or lower(d.fullName) like lower(concat('%', :query, '%')))
              and (:specialization is null or d.specialization = :specialization)
              and (:active is null or d.active = :active)
            order by d.fullName asc
            """)
    List<Doctor> search(@Param("query") String query,
                        @Param("specialization") String specialization,
                        @Param("active") Boolean active);

    @Query("select distinct d.specialization from Doctor d order by d.specialization")
    List<String> findAllSpecializations();
}
