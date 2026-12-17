package com.photoalbum.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Security configuration.
 *
 * The photo gallery is publicly readable, but the state-changing endpoints
 * (photo upload and delete) require authentication so anonymous callers can no
 * longer create or destroy data (CWE-862 / CWE-306). The admin credentials are
 * supplied via environment variables (app.admin.username / app.admin.password),
 * never hard-coded.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public InMemoryUserDetailsManager userDetailsService(
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.username:admin}") String adminUsername,
            @Value("${app.admin.password}") String adminPassword) {
        UserDetails admin = User.withUsername(adminUsername)
                .password(passwordEncoder.encode(adminPassword))
                .roles("ADMIN")
                .build();
        return new InMemoryUserDetailsManager(admin);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        RequestMatcher reviewPost = new AntPathRequestMatcher("/detail/*/review", "POST");
        RequestMatcher staffGallery = new AndRequestMatcher(
                new OrRequestMatcher(new AntPathRequestMatcher("/", "GET"),
                        new AntPathRequestMatcher("/", "HEAD")),
                request -> request.getParameterMap().containsKey("unitCode"));
        http
            // Protect only the new review command; legacy writes retain their contract.
            .csrf()
                .csrfTokenRepository(new CookieCsrfTokenRepository())
                .requireCsrfProtectionMatcher(reviewPost)
            .and()
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            .authorizeRequests()
                .requestMatchers(staffGallery, reviewPost).hasRole("ADMIN")
                // Default deny for state-changing operations (CWE-862 / CWE-306).
                .antMatchers(HttpMethod.POST, "/upload", "/detail/*/delete").authenticated()
                // Public, read-only photo gallery.
                .anyRequest().permitAll()
            .and()
            .httpBasic();
        return http.build();
    }
}
