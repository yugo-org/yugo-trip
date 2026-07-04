package com.yugo.trip.security;

import com.yugo.common.dto.auth.UserValidationResponse;
import com.yugo.common.enums.Role;
import com.yugo.trip.client.AuthServiceClient;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final AuthServiceClient authServiceClient;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestUri = request.getRequestURI();
        System.out.println("JwtAuthFilter invoked: " + requestUri);

        String authHeader = request.getHeader("Authorization");
        System.out.println("Authorization header: " + authHeader);

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                // Pass full header string as is
                UserValidationResponse user = authServiceClient.validateToken(authHeader, Collections.emptyList());

                String role = user.getRole();
                if (role == null || role.isBlank()) {
                    System.err.println("User role missing or empty");
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "User role missing in token");
                    return;
                }



                // Spring's hasRole()/hasAnyRole() expect a ROLE_ prefix.
                String authority = role.startsWith("ROLE_") ? role : "ROLE_" + role;
                List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(authority));


                // Create Authentication token
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                user.getUserId(),       // principal
                                authHeader.substring(7), // ✅ pass actual token as credentials (without "Bearer ")
                                authorities
                        );

                // Set in security context
                SecurityContextHolder.getContext().setAuthentication(authentication);

                // Set attributes for downstream use
                request.setAttribute("userId", user.getUserId());
                request.setAttribute("userRole", user.getRole());
                request.setAttribute("orgId", user.getOrgId());

            } catch (Exception e) {
                System.err.println("JwtAuthFilter token validation failed: " + e.getMessage());
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
                return;
            }
        } else {
            System.out.println("No valid Authorization header found, skipping authentication.");
        }

        filterChain.doFilter(request, response);
    }
}
