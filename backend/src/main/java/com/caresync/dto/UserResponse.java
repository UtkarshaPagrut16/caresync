package com.caresync.dto;

import com.caresync.entity.Role;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        boolean active,
        Long doctorId,
        String doctorName,
        LocalDateTime createdAt) {
}
