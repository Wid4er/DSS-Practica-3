package com.ejemplo.practica1.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    @Order(1)
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        // Solo la API stateless local queda exceptuada de CSRF; la web conserva su protección.
        return http.securityMatcher("/api/**")
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/products").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/products/*").hasRole("ADMIN")
                        .requestMatchers("/api/auth/**", "/api/orders/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        .anyRequest().denyAll())
                .httpBasic(b -> b.authenticationEntryPoint((req, res, ex) ->
                        jsonError(res, 401, "UNAUTHENTICATED", "Autenticación requerida")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                jsonError(res, 401, "UNAUTHENTICATED", "Autenticación requerida"))
                        .accessDeniedHandler((req, res, ex) ->
                                jsonError(res, 403, "FORBIDDEN", "No tienes permiso para esta operación")))
                .build();
    }

    @Bean
    SecurityFilterChain webSecurity(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/index", "/cart/**", "/images/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/products", "/products/search").permitAll()
                        .requestMatchers("/admin/**", "/products", "/products/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/products", true).permitAll())
                .logout(l -> l.logoutUrl("/logout").logoutSuccessUrl("/login?logout").permitAll())
                .csrf(Customizer.withDefaults())
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService users(PasswordEncoder encoder,
            @Value("${p3.auth.admin-password:}") String adminPassword,
            @Value("${p3.auth.user-password:}") String userPassword) {
        // Accesos locales de demostración: admin/admin y user/user; otras claves conservan el mínimo.
        if ((!"admin".equals(adminPassword) && adminPassword.length() < 12) || (!"user".equals(userPassword) && userPassword.length() < 12)) {
            throw new IllegalStateException("Configura las contraseñas con run-local.sh: admin y user admiten sus claves de demo; otras claves requieren 12 caracteres");
        }
        return new InMemoryUserDetailsManager(
                User.withUsername("admin").password(encoder.encode(adminPassword)).roles("ADMIN").build(),
                User.withUsername("user").password(encoder.encode(userPassword)).roles("USER").build());
    }

    private static void jsonError(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        if (status == 401) response.setHeader("WWW-Authenticate", "Basic realm=\"DSSShop local\"");
        response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}
