package com.caresync.dto;

import com.caresync.entity.Gender;

import java.time.LocalDate;

public record PatientResponse(
        Long id,
        String fullName,
        LocalDate dateOfBirth,
        int age,
        Gender gender,
        String phone,
        String email,
        String address,
        String bloodGroup,
        LocalDate registrationDate) {
}
