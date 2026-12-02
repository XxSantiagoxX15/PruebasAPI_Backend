package com.nomina.api.security;

import com.nomina.api.model.entity.OAuthToken;
import com.nomina.api.model.entity.User;
import com.nomina.api.repository.OAuthTokenRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;

@Component
@RequiredArgsConstructor
public class OAuth2TokenFilter extends OncePerRequestFilter {

    private final OAuthTokenRepository oAuthTokenRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        String token = extractBearerToken(request);
        if (token != null && token.startsWith("oauth2_")) {
            Optional<OAuthToken> tokenOpt = oAuthTokenRepository.findByAccessToken(token);
            if (tokenOpt.isPresent()) {
                OAuthToken oauthToken = tokenOpt.get();
                if (!oauthToken.isExpired()) {
                    User user = oauthToken.getUser();
                    if (user != null) {
                        List<String> scopes = oauthToken.getScopes() != null
                                ? Arrays.asList(oauthToken.getScopes().split(" "))
                                : List.of();
                        NominaAuthentication auth = new NominaAuthentication(user, "OAUTH2", scopes);
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                }
            }
        }

        chain.doFilter(request, response);
    }

    private String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
