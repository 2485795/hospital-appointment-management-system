package com.cts.hams.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Validates the gateway-signed identity envelope. Behaviour:
 *
 *  - If the signature header is present, it MUST verify (HMAC-SHA256 over
 *    userId|role|email|timestamp). Bad signature → 401 immediately. The
 *    SecurityContext is populated on success.
 *
 *  - If no signature header is present (anonymous request — e.g. a public
 *    /api/slots/available call), we pass through without setting auth.
 *    Spring Security's filter chain then enforces whichever rule matches
 *    the path (permitAll for public, authenticated for the rest).
 *
 * This means an attacker cannot forge identity headers to impersonate users,
 * but legitimate anonymous traffic to public endpoints still works.
 */
@Component
public class HeaderAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(HeaderAuthFilter.class);

    @Value("${internal.gateway.secret:}")
    private String internalGatewaySecret;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/api-docs")
                || path.equals("/swagger-ui.html")
                || path.startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        SecurityContextHolder.clearContext();

        String userId    = request.getHeader(GatewayHmacSigner.HEADER_USER_ID);
        String role      = request.getHeader(GatewayHmacSigner.HEADER_ROLE);
        String email     = request.getHeader(GatewayHmacSigner.HEADER_EMAIL);
        String timestamp = request.getHeader(GatewayHmacSigner.HEADER_TIMESTAMP);
        String signature = request.getHeader(GatewayHmacSigner.HEADER_SIGNATURE);

        // Anonymous request — let SecurityConfig enforce permitAll vs. authenticated
        if (signature == null || signature.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (internalGatewaySecret == null || internalGatewaySecret.isBlank()) {
            log.error("INTERNAL_GATEWAY_SECRET is not configured — rejecting signed request");
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Service is not configured for internal auth");
            return;
        }

        if (!GatewayHmacSigner.verify(
                internalGatewaySecret, userId, role, email, timestamp, signature)) {
            log.warn("Rejected request with invalid gateway signature | path={} userId={}",
                    request.getRequestURI(), userId);
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid gateway signature");
            return;
        }

        if (userId != null && role != null && !role.isBlank()) {
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role)));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}
