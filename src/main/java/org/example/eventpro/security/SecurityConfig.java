package org.example.eventpro.security;

import org.example.eventpro.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler
    ) throws Exception {
        http
                .cors(withDefaults())

                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/check-in").hasAnyRole("AGENT_CONTROLE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/events/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/events/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/events/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/events/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/events/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/promotions/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/promotions/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/promotions/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/promotions/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/categories/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/categories/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/categories/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/evnt-categories/**")
                        .hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/reservations/**").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/reservations/**").hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/payments/**").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/payments/**").hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/payments/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/payments/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/refunds/**").hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/refunds/**").hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/refunds/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/refunds/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.realmName("EventPro"));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

        @Bean
        public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
                return configuration.getAuthenticationManager();
        }

    @Bean
    public UserDetailsService userDetailsService(
                        UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${eventpro.security.users.admin.username}") String adminUsername,
            @Value("${eventpro.security.users.admin.password}") String adminPassword,
            @Value("${eventpro.security.users.organizer.username}") String organizerUsername,
            @Value("${eventpro.security.users.organizer.password}") String organizerPassword,
            @Value("${eventpro.security.users.agent.username}") String agentUsername,
            @Value("${eventpro.security.users.agent.password}") String agentPassword,
            @Value("${eventpro.security.users.client.username}") String clientUsername,
            @Value("${eventpro.security.users.client.password}") String clientPassword
    ) {
        UserDetailsService configuredUsers = new InMemoryUserDetailsManager(
                User.withUsername(adminUsername).password(passwordEncoder.encode(adminPassword)).roles("ADMIN").build(),
                User.withUsername(organizerUsername).password(passwordEncoder.encode(organizerPassword))
                        .roles("ORGANISATEUR").build(),
                User.withUsername(agentUsername).password(passwordEncoder.encode(agentPassword))
                        .roles("AGENT_CONTROLE").build(),
                User.withUsername(clientUsername).password(passwordEncoder.encode(clientPassword)).roles("CLIENT").build()
        );
                return username -> userRepository.findByEmail(username)
                                .map(SecurityConfig::toUserDetails)
                                .orElseGet(() -> configuredUsers.loadUserByUsername(username));
    }

            private static UserDetails toUserDetails(
                    org.example.eventpro.Domain.User user) {
                String role = switch (user.getRole()) {
                        case ADMIN -> "ADMIN";
                        case CLIENT -> "CLIENT";
                        case ORGANIZER -> "ORGANISATEUR";
                        case CONTROL_AGENT -> "AGENT_CONTROLE";
                };
                return User.withUsername(user.getEmail())
                                .password(user.getPassword())
                                .authorities("ROLE_" + role)
                                .disabled(!user.isActive())
                                .build();
        }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:4200"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
