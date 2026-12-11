package com.hims.iam.configuration;

import com.hims.iam.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * DEV profile security chain: applies the same authorization rules as
 * {@link SecurityConfig} (default-deny, JWT bearer auth, ADMIN-only resources)
 * so the dev profile is not an open backdoor. Provides the passwordEncoder bean.
 */
@Profile("dev")
@Configuration
public class DevSecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public DevSecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    @Order(1)
    public SecurityFilterChain devSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(eh -> eh.authenticationEntryPoint(
                        (request, response, ex) -> response.sendError(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login",
                                "/api/v1/auth/validate",
                                "/api/v1/auth/otp/generate",
                                "/api/v1/auth/otp/verify",
                                "/api/v1/auth/sso/mock-login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/sso/providers").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/hospitals/register").permitAll()
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        .requestMatchers("/api/v1/platform/**").hasRole("SUPERADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/hospitals/current").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/hospitals/current", "/api/v1/hospitals/current/onboarding").hasAnyRole("ADMIN", "SUPERADMIN")
                        .requestMatchers("/api/v1/users/**", "/api/v1/roles/**",
                                "/api/v1/permissions/**", "/api/v1/notification-templates/**").hasAnyRole("ADMIN", "SUPERADMIN")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}