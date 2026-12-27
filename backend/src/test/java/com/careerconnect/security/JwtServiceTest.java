package com.careerconnect.security;

import com.careerconnect.config.AppProperties;
import com.careerconnect.entity.User;
import com.careerconnect.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("unit-test-secret-key-with-more-than-thirty-two-bytes!!");
        props.getJwt().setIssuer("careerconnect-test");
        props.getJwt().setAccessTokenExpirationMs(60_000L);
        jwtService = new JwtService(props);
    }

    @Test
    void generatesAndValidatesAccessToken() {
        User user = new User("student@university.edu", "hashed", "Aarav Sharma", Role.STUDENT);
        user.setId(UUID.randomUUID());

        String token = jwtService.generateAccessToken(user);

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("student@university.edu");
        assertThat(jwtService.extractJti(token)).isNotBlank();
        assertThat(jwtService.parseClaims(token).get("role")).isEqualTo("STUDENT");
    }

    @Test
    void rejectsTamperedToken() {
        assertThat(jwtService.isTokenValid("invalid.jwt.token")).isFalse();
    }

    @Test
    void failsFastWhenSecretIsTooShort() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("too-short");
        assertThatThrownBy(() -> new JwtService(props))
                .isInstanceOf(IllegalStateException.class);
    }
}
