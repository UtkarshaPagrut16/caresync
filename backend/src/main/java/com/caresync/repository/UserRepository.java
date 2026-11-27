package com.caresync.repository;

import com.caresync.entity.Role;
import com.caresync.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByDoctorId(Long doctorId);

    boolean existsByDoctorIdAndIdNot(Long doctorId, Long userId);

    Optional<User> findByDoctorId(Long doctorId);

    long countByRoleAndActiveTrue(Role role);

    List<User> findAllByOrderByCreatedAtDesc();
}
