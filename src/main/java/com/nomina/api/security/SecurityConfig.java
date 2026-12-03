
package com.nomina.api.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final BasicAuthFilter basicAuthFilter;
    private final JwtAuthenticationFilter jwtFilter;
    private final ApiKeyAuthenticationFilter apiKeyFilter;
    private final OAuth2TokenFilter oauth2Filter;
    private final SessionAuthFilter sessionFilter;
    private final AuthTypeValidationFilter authTypeValidationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
                .cors(cors -> cors.configurationSource(corsSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm ->
                        sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth

                        // Permitir preflight CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Endpoints públicos de autenticación
                        .requestMatchers(
                                "/api/auth/login",
                                "/api/auth/register",
                                "/api/auth/refresh",
                                "/api/auth/oauth2/token",
                                "/api/auth/session/login",
                                "/api/auth/oauth2/clients",
                                "/api/auth/types",
                                "/api/health",
                                "/api/info"
                        ).permitAll()

                        // Swagger
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml"
                        ).permitAll()

                        // El resto requiere autenticación
                        .anyRequest().authenticated()
                )

                // Filtros personalizados
                .addFilterBefore(
                        basicAuthFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterAfter(jwtFilter, BasicAuthFilter.class)
                .addFilterAfter(apiKeyFilter, JwtAuthenticationFilter.class)
                .addFilterAfter(oauth2Filter, ApiKeyAuthenticationFilter.class)
                .addFilterAfter(sessionFilter, OAuth2TokenFilter.class)
                .addFilterAfter(
                        authTypeValidationFilter,
                        SessionAuthFilter.class
                )

                // Manejo de errores de autenticación y autorización
                .exceptionHandling(ex -> ex

                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpStatus.UNAUTHORIZED.value());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");

                            String json = String.format(
                                    "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Autenticación requerida. Use: JWT (Bearer token), API Key (X-API-Key), OAuth2, Session (X-Session-Id/Cookie), o Basic Auth\",\"path\":\"%s\",\"timestamp\":\"%s\"}",
                                    request.getRequestURI(),
                                    LocalDateTime.now().toString()
                            );

                            response.getWriter().write(json);
                            response.getWriter().flush();
                        })

                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");

                            String json = String.format(
                                    "{\"status\":403,\"error\":\"Forbidden\",\"message\":\"No tiene permisos para acceder a este recurso\",\"path\":\"%s\",\"timestamp\":\"%s\"}",
                                    request.getRequestURI(),
                                    LocalDateTime.now().toString()
                            );

                            response.getWriter().write(json);
                            response.getWriter().flush();
                        })
                )

                .httpBasic(basic -> basic.disable());

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsSource() {

        CorsConfiguration config = new CorsConfiguration();

        // Dominios autorizados
        config.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "http://localhost:8080",
                "https://pruebas-api-frontend.vercel.app"
        ));

        // Métodos HTTP permitidos
        config.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "DELETE",
                "PATCH",
                "OPTIONS"
        ));

        // Headers permitidos
        config.setAllowedHeaders(List.of("*"));

        // Headers que el frontend puede leer
        config.setExposedHeaders(List.of(
                "Authorization",
                "X-Session-Id",
                "X-API-Key"
        ));

        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);

        return source;
    }
}
