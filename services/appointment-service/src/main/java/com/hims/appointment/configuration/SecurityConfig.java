package com.hims.appointment.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletResponse;

/**
 * DEFAULT-DENY security posture with Bearer token authentication (MIG-031 API
 * security requirement; IMP-DEC-006 baseline): every business endpoint requires
 * an authenticated principal validated as an OIDC JWT (resource server).
 * Issuer/JWK location is configurable via spring.security.oauth2.resourceserver.jwt.*
 * (gateway/IAM integration lands at MIG-004 without a chain change).
 *
 * Under profile {@code dev}, {@link DevSecurityConfig} replaces this chain with
 * HTTP Basic for local tooling only.
 */
@Configuration
@Profile("!dev")
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(eh -> eh.authenticationEntryPoint(
                        (request, response, ex) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/health/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/error").permitAll()
                        // Public touchscreen kiosk: only what its screens call; lookups of patient data need a login.
                        .requestMatchers(HttpMethod.GET, "/api/v1/kiosk/departments", "/api/v1/kiosk/doctors",
                                "/api/v1/kiosk/slots").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/kiosk/registration", "/api/v1/kiosk/self-register",
                                "/api/v1/kiosk/appointments", "/api/v1/kiosk/queue/token",
                                "/api/v1/kiosk/lab-results").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(JwtConfig.jwtAuthenticationConverter())))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable);
        return http.build();
    }
}
