package org.akusher.staybook.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.akusher.staybook.auth.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean
    ApplicationRunner demoAccounts(AuthService auth,
                                   @Value("${ADMIN_PASSWORD:}") String admin,
                                   @Value("${GUEST_PASSWORD:}") String guest) {
        return args -> {
            auth.initializeAccount("admin@staybook.com", "ADMIN", admin);
            auth.initializeAccount("john.doe@example.com", "USER", guest);
        };
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http, AuthService auth,
                            @Value("${FRONTEND_ORIGIN:http://localhost:5173}") String origin) throws Exception {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(origin));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "Authorization"));

        // Only explicit bearer headers authenticate requests. No cookies or HTTP Basic.
        http.csrf(csrf -> csrf.disable())
                .cors(config -> config.configurationSource(request -> cors))
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .logout(config -> config.disable())
                .exceptionHandling(config -> config
                        .authenticationEntryPoint((req, res, ex) -> error(res, 401, "Authentication required"))
                        .accessDeniedHandler((req, res, ex) -> error(res, 403, "Access denied")))
                .authorizeHttpRequests(routes -> routes
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/rooms", "/api/rooms/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/ratings", "/api/rooms/*/reviews").permitAll()
                        .requestMatchers("/api/favorites", "/api/favorites/*", "/api/reviews/my",
                                "/api/bookings/*/review").hasRole("USER")
                        .requestMatchers("/api/auth/me", "/api/auth/logout").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/bookings").hasRole("USER")
                        .requestMatchers(HttpMethod.GET, "/api/bookings/my").hasRole("USER")
                        .requestMatchers(HttpMethod.PUT, "/api/bookings/*/cancel").hasRole("USER")
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .addFilterBefore(new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                                    FilterChain chain) throws ServletException, IOException {
                        String header = request.getHeader("Authorization");
                        if (header != null && header.startsWith("Bearer ") && header.length() == 71) {
                            auth.authenticate(header.substring(7)).ifPresent(account -> {
                                var role = new SimpleGrantedAuthority("ROLE_" + account.role());
                                var authentication = UsernamePasswordAuthenticationToken.authenticated(
                                        account, null, List.of(role));
                                SecurityContextHolder.getContext().setAuthentication(authentication);
                            });
                        }
                        chain.doFilter(request, response);
                    }
                }, AnonymousAuthenticationFilter.class);
        return http.build();
    }

    private static void error(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("""
                {"status":%d,"message":"%s"}
                """.formatted(status, message));
    }
}
