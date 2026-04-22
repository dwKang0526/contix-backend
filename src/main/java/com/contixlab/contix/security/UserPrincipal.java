package com.contixlab.contix.security;

import com.contixlab.contix.domain.user.User;
import com.contixlab.contix.domain.user.UserRole;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Spring Security UserDetails 구현체.
 * JWT 인증 필터에서 SecurityContext에 저장되는 객체.
 */
public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final UUID organizationId;
    private final String email;
    private final UserRole role;

    public UserPrincipal(UUID id, UUID organizationId, String email, UserRole role) {
        this.id             = id;
        this.organizationId = organizationId;
        this.email          = email;
        this.role           = role;
    }

    public static UserPrincipal from(User user) {
        return new UserPrincipal(
                user.getId(),
                user.getOrganizationId(),
                user.getEmail(),
                user.getRole()
        );
    }

    public UUID getId()             { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UserRole getRole()       { return role; }

    /** Spring Security 권한 — ROLE_MANAGER, ROLE_MEMBER 등 */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override public String getPassword()               { return null; }
    @Override public String getUsername()               { return email; }
    @Override public boolean isAccountNonExpired()      { return true; }
    @Override public boolean isAccountNonLocked()       { return true; }
    @Override public boolean isCredentialsNonExpired()  { return true; }
    @Override public boolean isEnabled()                { return true; }
}
