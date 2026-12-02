package com.nomina.api.security;

import com.nomina.api.model.entity.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Component
public class AuthTypeValidationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication instanceof NominaAuthentication nominaAuth) {
            User user = nominaAuth.getUser();
            String authMethod = nominaAuth.getAuthMethod();

            if (!user.canUseAuthType(authMethod)) {
                SecurityContextHolder.clearContext();

                response.setStatus(HttpStatus.FORBIDDEN.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding("UTF-8");

                String allowedMethods = user.getRole().getAllowedAuthTypes().stream()
                        .map(at -> "\"" + at.getCode() + "\"")
                        .collect(Collectors.joining(", "));

                String json = String.format(
                        "{\"status\":403,\"error\":\"Forbidden\",\"message\":\"El usuario '%s' con rol '%s' no tiene permitido autenticarse con '%s'. Métodos permitidos: [%s]\",\"path\":\"%s\",\"timestamp\":\"%s\"}",
                        user.getUsername(),
                        user.getRole().getCode(),
                        authMethod,
                        allowedMethods,
                        request.getRequestURI(),
                        LocalDateTime.now().toString()
                );

                response.getWriter().write(json);
                response.getWriter().flush();
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
