package com.dhrms.recruitment_service.config;

import com.dhrms.recruitment_service.security.SecurityErrorHandlers;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final SecurityErrorHandlers errorHandlers;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())   // API sans session ni cookie : pas de CSRF
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e
                    .authenticationEntryPoint(errorHandlers)
                    .accessDeniedHandler(errorHandlers))
            .authorizeHttpRequests(auth -> auth
                // ---- routes publiques ----
                .requestMatchers(
    "/swagger-ui.html",
    "/swagger-ui/**",
    "/v3/api-docs/**",
    "/recruitment-service-openapi.yaml"
).permitAll()
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/job-offers", "/api/job-offers/*").permitAll()

                // ---- offres : gestion réservée aux RH ----
                .requestMatchers(HttpMethod.POST, "/api/job-offers").hasRole("HR_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/job-offers/*").hasRole("HR_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/job-offers/*/status").hasRole("HR_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/job-offers/*").hasRole("HR_ADMIN")

                // ---- candidats ----
                .requestMatchers(HttpMethod.POST, "/api/candidates", "/api/candidates/*/documents")
                        .hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/candidates").hasAnyRole("HR_ADMIN", "MANAGER")

                // ---- candidatures ----
                .requestMatchers(HttpMethod.POST, "/api/applications", "/api/applications/*/withdraw")
                        .hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/applications/me").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/applications").hasAnyRole("HR_ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.PATCH, "/api/applications/*/status").hasAnyRole("HR_ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/applications/*/accept").hasRole("HR_ADMIN")

                // ---- entretiens ----
                .requestMatchers(HttpMethod.POST, "/api/applications/*/interviews").hasAnyRole("HR_ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.GET, "/api/interviews").hasAnyRole("HR_ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/interviews/*").hasAnyRole("HR_ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.PATCH, "/api/interviews/*/result").hasAnyRole("HR_ADMIN", "MANAGER")

                // ---- propositions ----
                .requestMatchers(HttpMethod.POST, "/api/applications/*/proposals").hasRole("HR_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/proposals/*/respond").hasRole("CANDIDATE")

                // ---- onboarding ----
                .requestMatchers("/api/onboarding/**").hasRole("HR_ADMIN")

                // ---- le reste : authentifié ; la propriété est vérifiée dans les services ----
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth
                    .authenticationEntryPoint(errorHandlers)
                    .accessDeniedHandler(errorHandlers)
                    .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /** Keycloak place les rôles dans realm_access.roles ; on les transforme en ROLE_xxx. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
        });
        return converter;
    }
}