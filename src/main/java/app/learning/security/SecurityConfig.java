package app.learning.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

import app.learning.AppProperties;

@Configuration
public class SecurityConfig {

    /**
     * No inline scripts and nothing loaded from other sites. KaTeX sets inline
     * style attributes, so styles allow 'unsafe-inline'.
     */
    static final String CONTENT_SECURITY_POLICY = String.join(
            "; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline'",
            "img-src 'self' data:",
            "font-src 'self'",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth.requestMatchers(
                                "/login", "/css/**", "/js/**", "/vendor/**", "/favicon.svg", "/error")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .formLogin(form -> form.loginPage("/login")
                        .defaultSuccessUrl("/", false)
                        .failureHandler(new LoginFailureHandler())
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?signedOut"))
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicy.NO_REFERRER)));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** The single account, built from APP_USERNAME and APP_PASSWORD_HASH (or APP_PASSWORD). */
    @Bean
    UserDetailsService users(AppProperties props, PasswordEncoder encoder, LoginAttempts attempts) {
        String hash = storedHash(props, encoder);
        String username = props.username().strip();

        return name -> {
            if (name == null || !name.strip().equalsIgnoreCase(username)) {
                throw new UsernameNotFoundException("Unknown user");
            }

            return User.withUsername(username)
                    .password(hash)
                    .accountLocked(attempts.isLocked(username))
                    .roles("OWNER")
                    .build();
        };
    }

    /** Either setting may be missing (null), so both are checked before use. */
    static String storedHash(AppProperties props, PasswordEncoder encoder) {
        String configuredHash = props.passwordHash();
        if (configuredHash != null && !configuredHash.isBlank()) {
            String hash = configuredHash.strip();

            // Accept a bare bcrypt hash such as the one "caddy hash-password" prints.
            boolean namesItsEncoder = hash.startsWith("{");
            if (namesItsEncoder) {
                return hash;
            }

            return "{bcrypt}" + hash;
        }

        String password = props.password();
        if (password != null && !password.isBlank()) {
            return encoder.encode(password);
        }

        throw new IllegalStateException(
                "No sign-in password is set. Set APP_PASSWORD_HASH (a bcrypt hash) or APP_PASSWORD.");
    }
}
