package com.nomina.api.security;

import com.nomina.api.model.entity.User;
import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

@Getter
public class NominaAuthentication extends AbstractAuthenticationToken {

    private final User user;
    private final String authMethod;
    private final List<String> oauthScopes;

    public NominaAuthentication(User user, String authMethod) {
        this(user, authMethod, null);
    }

    public NominaAuthentication(User user, String authMethod, List<String> oauthScopes) {
        super(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getCode())));
        this.user = user;
        this.authMethod = authMethod;
        this.oauthScopes = oauthScopes;
        setAuthenticated(true);
    }

    @Override public Object getCredentials() { return null; }
    @Override public Object getPrincipal() { return user.getUsername(); }
}
