package com.caresync.service;

import com.caresync.dto.AuthResponse;
import com.caresync.dto.DtoMapper;
import com.caresync.dto.LoginRequest;
import com.caresync.dto.RegisterRequest;
import com.caresync.dto.UserResponse;
import com.caresync.entity.Role;
import com.caresync.entity.User;
import com.caresync.exception.AccountInactiveException;
import com.caresync.exception.BusinessRuleException;
import com.caresync.exception.ConflictException;
import com.caresync.exception.ResourceNotFoundException;
import com.caresync.exception.UnauthorizedException;
import com.caresync.repository.UserRepository;
import com.caresync.security.CurrentUserService;
import com.caresync.security.JwtService;
import com.caresync.security.UserPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login and self-registration.
 * Login: find user by email -> BCrypt-compare password -> check active -> issue JWT.
 * Logout is done by the frontend deleting its token (the API is stateless).
 */
@Service
public class AuthService {

    private static final String INVALID_LOGIN = "Invalid email or password.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUserService currentUserService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new BusinessRuleException("Administrator accounts cannot be self-registered. "
                    + "Choose Receptionist or Doctor.");
        }
        String email = InputNormalizer.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with email " + email + " already exists.");
        }
        User user = new User();
        user.setFullName(InputNormalizer.cleanName(request.fullName()));
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(false); // waits for administrator approval
        return DtoMapper.toUserResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new UnauthorizedException(INVALID_LOGIN));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException(INVALID_LOGIN);
        }
        if (!user.isActive()) {
            throw new AccountInactiveException("Your account is not active yet. "
                    + "An administrator must approve it before you can log in.");
        }
        if (user.getRole() == Role.DOCTOR && user.getDoctor() == null) {
            throw new AccountInactiveException("Your doctor account is not linked to a doctor profile. "
                    + "Ask the administrator to link it.");
        }

        UserPrincipal principal = UserPrincipal.from(user);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtService.getExpiryFromNow(), DtoMapper.toUserResponse(user));
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser() {
        Long id = currentUserService.get().getId();
        return userRepository.findById(id)
                .map(DtoMapper::toUserResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
