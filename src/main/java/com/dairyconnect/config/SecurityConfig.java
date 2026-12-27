package com.dairyconnect.config;

import com.dairyconnect.entity.Role;
import com.dairyconnect.repository.UserRepository;
import com.dairyconnect.security.ActiveUserFilter;
import com.dairyconnect.security.CustomUserDetails;
import com.dairyconnect.security.RoleRedirect;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final UserRepository userRepository;

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public AuthenticationSuccessHandler roleSuccessHandler() {
        return (request, response, authentication) -> {
            Role role = ((CustomUserDetails) authentication.getPrincipal()).getUser().getRole();
            response.sendRedirect(request.getContextPath() + RoleRedirect.dashboardFor(role));
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, AuthenticationSuccessHandler roleSuccessHandler) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/register/**", "/css/**", "/js/**", "/images/**", "/error", "/access-denied").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/farmer/**").hasRole("FARMER")
                .requestMatchers("/consumer/**").hasRole("CONSUMER")
                .requestMatchers("/delivery/**").hasRole("DELIVERY_PARTNER")
                .requestMatchers("/subscription/**").hasAnyRole("FARMER", "DELIVERY_PARTNER")
                .requestMatchers("/complaints/**").hasAnyRole("FARMER", "CONSUMER", "DELIVERY_PARTNER")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .successHandler(roleSuccessHandler)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout").invalidateHttpSession(true).deleteCookies("JSESSIONID"))
            .sessionManagement(s -> s.sessionFixation(f -> f.migrateSession()))
            .exceptionHandling(e -> e.accessDeniedPage("/access-denied"))
            .addFilterBefore(new ActiveUserFilter(userRepository), AuthorizationFilter.class);
        return http.build();
    }
}
