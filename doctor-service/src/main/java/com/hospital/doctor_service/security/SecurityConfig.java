package com.hospital.doctor_service.security;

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

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Public - anyone can browse doctors
                .requestMatchers(HttpMethod.GET, "/api/v1/doctors").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/doctors/{id}").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/doctors/search").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/doctors/{id}/availability").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/doctors/{id}/reviews").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/doctors/recommend").permitAll()

                // OpenAPI docs
                .requestMatchers("/swagger-ui/**", "/api-docs/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/actuator/health").permitAll()

                // Admin only
                .requestMatchers(HttpMethod.POST, "/api/v1/doctors").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/doctors/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/doctors/{id}/status").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/doctors/admin/**").hasRole("ADMIN")

                // Doctor manages own profile & schedule
                .requestMatchers(HttpMethod.PUT, "/api/v1/doctors/{id}").hasAnyRole("DOCTOR", "ADMIN")
                .requestMatchers("/api/v1/doctors/{id}/availability/**").hasAnyRole("DOCTOR", "ADMIN")
                .requestMatchers("/api/v1/doctors/{id}/blocked-dates/**").hasAnyRole("DOCTOR", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/doctors/{id}/upload-photo").hasAnyRole("DOCTOR", "ADMIN")

                // AI features
                .requestMatchers("/api/v1/doctors/ai/**").hasAnyRole("DOCTOR", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/doctors/{id}/ai/generate-bio").hasAnyRole("DOCTOR", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/doctors/ai/extract-cv").hasAnyRole("DOCTOR", "ADMIN")

                // Reviews - patients post, doctors/admins flag
                .requestMatchers(HttpMethod.POST, "/api/v1/doctors/{id}/reviews").hasRole("PATIENT")
                .requestMatchers(HttpMethod.POST, "/api/v1/doctors/{id}/reviews/{reviewId}/flag").hasAnyRole("DOCTOR", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/doctors/{id}/reviews/{reviewId}").hasRole("ADMIN")

                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
