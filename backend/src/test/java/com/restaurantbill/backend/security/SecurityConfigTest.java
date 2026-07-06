package com.restaurantbill.backend.security;

import com.restaurantbill.backend.repository.UserRepository;
import com.restaurantbill.backend.security.JwtAuthenticationFilter;
import com.restaurantbill.backend.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(SecurityConfig.class)
            .withBean(UserRepository.class, () -> Mockito.mock(UserRepository.class))
            .withBean(JwtUtil.class, () -> Mockito.mock(JwtUtil.class))
            .withBean(JwtAuthenticationFilter.class, () -> new JwtAuthenticationFilter(
                    Mockito.mock(JwtUtil.class),
                    username -> {
                        throw new UsernameNotFoundException("test user");
                    }
            ))
            .withPropertyValues(
                    "app.jwt.secret=this-is-a-very-long-secret-for-local-development-only-restaurant-bill-auth",
                    "app.jwt.expirationMs=86400000"
            );

    @Test
    void createsSecurityBeansWithoutCircularReference() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(SecurityFilterChain.class);
            assertThat(context).hasBean("authenticationManager");
        });
    }
}
