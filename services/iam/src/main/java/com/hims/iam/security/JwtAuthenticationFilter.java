package com.hims.iam.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/** Bearer-JWT authentication filter: verifies signature/expiry and revocation, then populates the security context. */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final TokenRevocationService revocationService;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService, TokenRevocationService revocationService) {
        this.jwtTokenService = jwtTokenService;
        this.revocationService = revocationService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            Claims claims = jwtTokenService.parse(token);
            if (claims != null && !revocationService.isRevoked(token)) {
                List<SimpleGrantedAuthority> authorities = jwtTokenService.roles(claims).stream()
                        .map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase(Locale.ROOT)))
                        .toList();
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities);
                Long uid = claims.get(JwtTokenService.CLAIM_UID, Long.class);
                Long unit = claims.get(JwtTokenService.CLAIM_UNIT, Long.class);
                auth.setDetails(new AuthContext(uid, unit));
                SecurityContextHolder.getContext().setAuthentication(auth);
                // PhiAccessLogFilter reads it after the security chain has cleared the holder
                new RequestAttributeSecurityContextRepository().saveContext(SecurityContextHolder.getContext(), request, response);
            }
        }
        chain.doFilter(request, response);
    }
}
