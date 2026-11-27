package com.caresync.service;

import com.caresync.dto.ChangePasswordRequest;
import com.caresync.dto.CreateUserRequest;
import com.caresync.dto.DtoMapper;
import com.caresync.dto.UpdateProfileRequest;
import com.caresync.dto.UpdateUserRequest;
import com.caresync.dto.UserResponse;
import com.caresync.entity.Doctor;
import com.caresync.entity.Role;
import com.caresync.entity.User;
import com.caresync.exception.BusinessRuleException;
import com.caresync.exception.ConflictException;
import com.caresync.exception.ResourceNotFoundException;
import com.caresync.repository.DoctorRepository;
import com.caresync.repository.UserRepository;
import com.caresync.security.CurrentUserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** User management (admin) and "my profile" actions (every user). */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    public UserService(UserRepository userRepository, DoctorRepository doctorRepository,
                       PasswordEncoder passwordEncoder, CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream().map(DtoMapper::toUserResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return DtoMapper.toUserResponse(getUser(id));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String email = InputNormalizer.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with email " + email + " already exists.");
        }
        User user = new User();
        user.setFullName(InputNormalizer.cleanName(request.fullName()));
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        user.setDoctor(resolveDoctorLink(request.role(), request.doctorId(), null, true));
        return DtoMapper.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = getUser(id);
        Long currentUserId = currentUserService.get().getId();

        if (user.getId().equals(currentUserId)) {
            if (request.role() != Role.ADMIN) {
                throw new BusinessRuleException("You cannot remove your own administrator role.");
            }
            if (!request.active()) {
                throw new BusinessRuleException("You cannot deactivate your own account.");
            }
        }
        if (user.getRole() == Role.ADMIN && user.isActive()
                && (request.role() != Role.ADMIN || !request.active())
                && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new BusinessRuleException("CareSync must keep at least one active administrator.");
        }

        user.setFullName(InputNormalizer.cleanName(request.fullName()));
        user.setRole(request.role());
        user.setActive(request.active());
        user.setDoctor(resolveDoctorLink(request.role(), request.doctorId(), user.getId(), request.active()));
        return DtoMapper.toUserResponse(user);
    }

    @Transactional
    public void delete(Long id) {
        User user = getUser(id);
        if (user.getId().equals(currentUserService.get().getId())) {
            throw new BusinessRuleException("You cannot delete your own account.");
        }
        if (user.getRole() == Role.ADMIN && user.isActive() && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new BusinessRuleException("CareSync must keep at least one active administrator.");
        }
        userRepository.delete(user);
    }

    @Transactional
    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = getUser(currentUserService.get().getId());
        user.setFullName(InputNormalizer.cleanName(request.fullName()));
        return DtoMapper.toUserResponse(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = getUser(currentUserService.get().getId());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessRuleException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BusinessRuleException("New password must be different from the current password.");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
    }

    /**
     * DOCTOR accounts must point to exactly one doctor profile (required when the account is active).
     * Other roles never keep a doctor link.
     */
    private Doctor resolveDoctorLink(Role role, Long doctorId, Long userId, boolean active) {
        if (role != Role.DOCTOR) {
            return null;
        }
        if (doctorId == null) {
            if (active) {
                throw new BusinessRuleException("Select the doctor profile to link with this doctor account.");
            }
            return null;
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", doctorId));
        boolean linkedElsewhere = userId == null
                ? userRepository.existsByDoctorId(doctorId)
                : userRepository.existsByDoctorIdAndIdNot(doctorId, userId);
        if (linkedElsewhere) {
            throw new ConflictException(doctor.getFullName() + " is already linked to another user account.");
        }
        return doctor;
    }

    private User getUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
