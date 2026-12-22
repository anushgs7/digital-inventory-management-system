package com.stockwise.inventory.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;

/**
 * Login and access rules.
 *
 * <p>This is the single place that says which role may open which URL. Hiding a menu
 * link in a page is only a convenience; these rules are what actually protect the data.
 *
 * <table>
 *   <caption>Access by role</caption>
 *   <tr><th>URL</th><th>Owner</th><th>Inventory manager</th><th>Cashier</th></tr>
 *   <tr><td>/users</td><td>yes</td><td>no</td><td>no</td></tr>
 *   <tr><td>/products, /stock</td><td>yes</td><td>yes</td><td>no</td></tr>
 *   <tr><td>/billing, /sales</td><td>yes</td><td>no</td><td>yes</td></tr>
 * </table>
 */
@Configuration
public class SecurityConfig {

    private static final String OWNER = "OWNER";
    private static final String MANAGER = "INVENTORY_MANAGER";
    private static final String CASHIER = "CASHIER";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, SessionRegistry sessionRegistry) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/webjars/**", "/error").permitAll()
                .requestMatchers("/users/**").hasRole(OWNER)
                .requestMatchers("/products/**", "/stock/**").hasAnyRole(OWNER, MANAGER)
                .requestMatchers("/billing", "/sales/**", "/api/**").hasAnyRole(OWNER, CASHIER)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            // Scripts calling /api get a plain 401 instead of a redirect to the login page.
            .exceptionHandling(errors -> errors
                .defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/api/**"))
                .defaultAuthenticationEntryPointFor(
                        new LoginUrlAuthenticationEntryPoint("/login"),
                        AnyRequestMatcher.INSTANCE))
            // Sessions are tracked so that disabling a user logs them out at once.
            .sessionManagement(sessions -> sessions
                .sessionConcurrency(concurrency -> concurrency
                    .maximumSessions(-1)
                    .sessionRegistry(sessionRegistry)
                    .expiredUrl("/login?expired")));
        // CSRF protection is on by default and stays on.
        return http.build();
    }

    /** Passwords are stored only as BCrypt hashes. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Tells the registry when a session ends. */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}
