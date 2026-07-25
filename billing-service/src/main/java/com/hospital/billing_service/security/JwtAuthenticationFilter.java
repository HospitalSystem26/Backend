package com.hospital.billing_service.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                // Parse once — all claim extraction happens from this single Claims object.
                // This eliminates the previous pattern of validateToken() + N separate
                // extractClaim() calls, each of which re-parsed the token and could throw
                // an uncaught RuntimeException that bypassed GlobalExceptionHandler.
                Claims claims = jwtUtil.extractAllClaims(token);

                String tokenType = claims.get("type", String.class);
                if (!"access".equals(tokenType)) {
                    log.warn("Rejected token with type='{}' (expected 'access') on path={}",
                            tokenType, request.getRequestURI());
                    filterChain.doFilter(request, response);
                    return;
                }

                String email  = claims.getSubject();
                String role   = claims.get("role", String.class);
                String userId = claims.get("userId", String.class);

                if (role != null) {
                    String authority = role.startsWith("ROLE_") ? role : "ROLE_" + role;

                    var auth = new UsernamePasswordAuthenticationToken(
                            email, userId,
                            List.of(new SimpleGrantedAuthority(authority)));
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);

                    log.debug("Authenticated user={} role={} authority={} path={}",
                            email, role, authority, request.getRequestURI());
                } else {
                    log.warn("JWT has no 'role' claim — user={} path={}", email, request.getRequestURI());
                }

            } catch (ExpiredJwtException ex) {
                log.warn("JWT expired on path={}: {}", request.getRequestURI(), ex.getMessage());
            } catch (SignatureException ex) {
                log.warn("JWT signature invalid on path={}: {}", request.getRequestURI(), ex.getMessage());
            } catch (MalformedJwtException ex) {
                log.warn("Malformed JWT on path={}: {}", request.getRequestURI(), ex.getMessage());
            } catch (UnsupportedJwtException ex) {
                log.warn("Unsupported JWT on path={}: {}", request.getRequestURI(), ex.getMessage());
            } catch (IllegalArgumentException ex) {
                log.warn("JWT claims string is empty on path={}: {}", request.getRequestURI(), ex.getMessage());
            }
            // On any JWT exception above, SecurityContext remains unauthenticated.
            // Spring Security will then return 401/403 appropriately.
        }

        filterChain.doFilter(request, response);
    }
}
