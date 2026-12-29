package carrental.api;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/** One admin user, who logs in with a session cookie. Everything under /api/admin needs that login. */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService users(@Value("${carrental.admin-password}") String password, PasswordEncoder encoder) {
        if (password.isBlank()) {
            throw new IllegalStateException("Set the ADMIN_PASSWORD environment variable before starting the API.");
        }
        return new InMemoryUserDetailsManager(
                User.withUsername("admin").password(encoder.encode(password)).roles("ADMIN").build());
    }

    @Bean
    public SecurityFilterChain security(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(requests -> requests
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().permitAll());
        http.formLogin(login -> login
                .loginProcessingUrl("/api/admin/login")
                .successHandler((request, response, user) -> response.setStatus(HttpStatus.NO_CONTENT.value()))
                .failureHandler((request, response, e) ->
                        writeProblem(response, HttpStatus.UNAUTHORIZED, "Wrong username or password.")));
        http.logout(logout -> logout
                .logoutUrl("/api/admin/logout")
                .logoutSuccessHandler((request, response, user) -> response.setStatus(HttpStatus.NO_CONTENT.value())));
        http.exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, e) ->
                        writeProblem(response, HttpStatus.UNAUTHORIZED, "Please log in as admin."))
                .accessDeniedHandler((request, response, e) ->
                        writeProblem(response, HttpStatus.FORBIDDEN, "The request was refused. Reload and try again.")));
        // Admin changes must repeat a token from a cookie in a header, which other websites cannot do.
        // The public endpoints ignore the login cookie, so they have nothing for another site to abuse.
        http.csrf(csrf -> csrf.spa().ignoringRequestMatchers(
                "/api/rentals", "/api/returns", "/api/cancellations", "/api/admin/login"));
        return http.build();
    }

    /** Same shape as the errors from ApiExceptionHandler. Messages here are fixed text, so need no escaping. */
    private static void writeProblem(HttpServletResponse response, HttpStatus status, String detail)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write("{\"title\":\"%s\",\"status\":%d,\"detail\":\"%s\"}"
                .formatted(status.getReasonPhrase(), status.value(), detail));
    }
}
