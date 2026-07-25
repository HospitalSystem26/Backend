package com.hospital.billing_service.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Public
                        .requestMatchers("/swagger-ui/**", "/api-docs/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/actuator/health").permitAll()

                        // Payment callbacks (webhooks from Flutterwave/Payaza - no JWT)
                        .requestMatchers("/api/v1/billing/payment/flutterwave/webhook").permitAll()
                        .requestMatchers("/api/v1/billing/payment/payaza/webhook").permitAll()
                        .requestMatchers("/api/v1/billing/payment/flutterwave/callback").permitAll()
                        .requestMatchers("/api/v1/billing/payment/payaza/callback").permitAll()

                        // Internal invoice generation (called by appointment service)
                        .requestMatchers(HttpMethod.POST, "/api/v1/billing/generate-invoice").authenticated()

                        // Patient views own invoices and pays
                        .requestMatchers(HttpMethod.GET, "/api/v1/billing/my-invoices").hasRole("PATIENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/billing/invoices/{id}").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/billing/invoices/{id}/pay/**").authenticated()

                        // Doctor sees their billing
                        .requestMatchers(HttpMethod.GET, "/api/v1/billing/doctor/**").hasAnyRole("DOCTOR", "ADMIN")

                        // AI features
                        .requestMatchers(HttpMethod.POST, "/api/v1/billing/invoices/{id}/ai/**").authenticated()

                        // PDF download
                        .requestMatchers(HttpMethod.GET, "/api/v1/billing/invoices/{id}/pdf").authenticated()

                        // Admin and Receptionist
                        .requestMatchers("/api/v1/billing/admin/**").hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/billing/invoices/{id}/waive").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/billing/invoices/{id}/discount").hasRole("ADMIN")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}