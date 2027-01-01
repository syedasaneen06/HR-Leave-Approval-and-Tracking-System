package com.gsss.hrapproval;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    
@Bean
public UserDetailsService userDetailsService(
        AppUserRepository repository) {

    return username -> {

        AppUser user = repository
                .findByUsername(username)
                .orElseThrow(() ->
                    new org.springframework.security.core.userdetails
                        .UsernameNotFoundException("User not found"));

        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole())
                .disabled(!Boolean.TRUE.equals(user.getActive()))
                .build();
    };
}

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http.authorizeHttpRequests(auth -> auth

            .requestMatchers(
                "/login",
                "/css/**",
                "/js/**",
                "/images/**"
            ).permitAll()

            .requestMatchers(
                "/faculty/**",
                "/leave/**",
                "/responsibilities",
                "/responsibilities/**"
            ).hasRole("FACULTY")

            .requestMatchers("/hod/**")
                .hasRole("HOD")

            .requestMatchers("/hr/**")
                .hasRole("HR")

            .requestMatchers("/principal/**")
                .hasRole("PRINCIPAL")

            .requestMatchers("/mainhr/**")
                .hasRole("MAIN_HR")

            .anyRequest().authenticated()
        )

        .formLogin(form -> form
            .loginPage("/login")

            .successHandler(
                (request, response, authentication) -> {

                String role = authentication
                        .getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority();

                String dashboard = switch (role) {

                    case "ROLE_HOD" ->
                        "/hod/dashboard";

                    case "ROLE_HR" ->
                        "/hr/dashboard";

                    case "ROLE_PRINCIPAL" ->
                        "/principal/dashboard";

                    case "ROLE_MAIN_HR" ->
                        "/mainhr/dashboard";

                    default ->
                        "/faculty/dashboard";
                };

                response.sendRedirect(dashboard);
            })

            .permitAll()
        )

        .logout(logout -> logout
            .logoutSuccessUrl("/login")
        );

        return http.build();
    }
}