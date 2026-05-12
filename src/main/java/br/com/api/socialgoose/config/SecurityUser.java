package br.com.api.socialgoose.config;

import br.com.api.socialgoose.modules.user.domain.User;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class SecurityUser implements UserDetails {

    private final Long id;
    private final UUID uuid;
    private final String username;
    private final String email;
    private final String password;
    private final boolean active;
    private final boolean verified;
    private final boolean requirePasswordChange;
    private final Collection<? extends GrantedAuthority> authorities;

    public SecurityUser(User user) {
        this.id = user.getId();
        this.uuid = user.getUuid();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.password = user.getPasswordHash();
        this.active = user.isActive();
        this.verified = user.isVerified();
        this.requirePasswordChange = user.isRequirePasswordChange();
        this.authorities = extractAuthorities(user);
    }

    private static Collection<? extends GrantedAuthority> extractAuthorities(User user) {
        Set<GrantedAuthority> roleAuthorities = user.getRoles().stream()
            .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
            .collect(Collectors.toSet());
        
        Set<GrantedAuthority> permissionAuthorities = user.getRoles().stream()
            .flatMap(role -> role.getPermissions().stream())
            .map(perm -> new SimpleGrantedAuthority(perm.getName()))
            .collect(Collectors.toSet());
        
        roleAuthorities.addAll(permissionAuthorities);
        return roleAuthorities;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
