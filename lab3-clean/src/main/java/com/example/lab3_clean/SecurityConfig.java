package com.example.lab3_clean;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.sql.DataSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // ВИМИКАЄМО CSRF, щоб форма працювала і не було помилки 403
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests((requests) -> requests
                        // Дозволяємо доступ до статичних ресурсів (якщо є)
                        .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()
                        // Всі інші запити вимагають авторизації
                        .anyRequest().authenticated()
                )
                .formLogin((form) -> form
                        .permitAll()
                        .defaultSuccessUrl("/", true) // Після входу перекидає на головну
                )
                .logout((logout) -> logout.permitAll());

        return http.build();
    }

    @Bean
    public UserDetailsManager userDetailsManager(DataSource dataSource) {
        JdbcUserDetailsManager jdbcManager = new JdbcUserDetailsManager(dataSource);

        // Налаштовуємо SQL-запити для пошуку користувача та його ролі
        jdbcManager.setUsersByUsernameQuery("SELECT username, password, enabled FROM users WHERE username=?");
        jdbcManager.setAuthoritiesByUsernameQuery("SELECT username, role FROM users WHERE username=?");

        return jdbcManager;
    }

    // Використовуємо NoOpPasswordEncoder (без шифрування), як у методичці
    @SuppressWarnings("deprecation")
    @Bean
    public PasswordEncoder passwordEncoder() {
        return NoOpPasswordEncoder.getInstance();
    }
}