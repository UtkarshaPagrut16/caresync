package com.caresync.security;

import com.caresync.entity.Role;
import com.caresync.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * The logged-in user as Spring Security sees it. Role ADMIN becomes authority "ROLE_ADMIN",
 * which is what @PreAuthorize("hasRole('ADMIN')") checks.
 */
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String password;
    private final Role role;
    private final boolean active;
    private final Long doctorId;

    public UserPrincipal(Long id, String fullName, String email, String password,
                         Role role, boolean active, Long doctorId) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.role = role;
        this.active = active;
        this.doctorId = doctorId;
    }

    public static UserPrincipal from(User user) {
        Long doctorId = user.getDoctor() != null ? user.getDoctor().getId() : null;
        return new UserPrincipal(user.getId(), user.getFullName(), user.getEmail(), user.getPassword(),
                user.getRole(), user.isActive(), doctorId);
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public Long getDoctorId() { return doctorId; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return password; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isEnabled() { return active; }
}
