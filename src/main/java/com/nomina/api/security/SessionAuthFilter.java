package com.nomina.api.security;

import com.nomina.api.model.entity.User;
import com.nomina.api.model.entity.UserSession;
import com.nomina.api.repository.UserSessionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SessionAuthFilter extends OncePerRequestFilter {

    private final UserSessionRepository sessionRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        String sessionId = null;

        // Check header first
        String headerSession = request.getHeader("X-Session-Id");
        if (StringUtils.hasText(headerSession)) {
            sessionId = headerSession;
        }

        // Then check cookies
        if (sessionId == null && request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("NOMINA_SESSION".equals(cookie.getName())) {
                    sessionId = cookie.getValue();
                    break;
                }
            }
        }

        if (StringUtils.hasText(sessionId)) {
            Optional<UserSession> sessionOpt = sessionRepository.findBySessionId(sessionId);
            if (sessionOpt.isPresent()) {
                UserSession session = sessionOpt.get();
                if (!session.isExpired()) {
                    User user = session.getUser();
                    NominaAuthentication auth = new NominaAuthentication(user, "SESSION");
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }

        chain.doFilter(request, response);
    }
}
