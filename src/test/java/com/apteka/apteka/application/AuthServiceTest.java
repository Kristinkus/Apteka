package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.AuthDtos;
import com.apteka.apteka.domain.exception.BusinessException;
import com.apteka.apteka.domain.exception.NotFoundException;
import com.apteka.apteka.domain.model.RoleType;
import com.apteka.apteka.infrastructure.persistence.entity.RefreshTokenEntity;
import com.apteka.apteka.infrastructure.persistence.entity.RoleEntity;
import com.apteka.apteka.infrastructure.persistence.entity.UserEntity;
import com.apteka.apteka.infrastructure.persistence.repository.RefreshTokenRepository;
import com.apteka.apteka.infrastructure.persistence.repository.RoleRepository;
import com.apteka.apteka.infrastructure.persistence.repository.UserRepository;
import com.apteka.apteka.infrastructure.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Модульные тесты AuthService: регистрация, логин, refresh (моки репозиториев и JWT). */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;

    @InjectMocks
    AuthService authService;

    RoleEntity userRole;
    UserEntity user;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, roleRepository, refreshTokenRepository,
                passwordEncoder, jwtService, 14L);
        userRole = new RoleEntity();
        userRole.setId(1L);
        userRole.setName(RoleType.USER);
        user = new UserEntity();
        user.setId(1L);
        user.setEmail("test@example.com");
        user.setFullName("Test User");
        user.setPasswordHash("hashed");
        user.setRoles(Set.of(userRole));
    }

    @Test
    @DisplayName("Регистрация: успешное создание пользователя")
    void register_success() {
        when(userRepository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findByName(RoleType.USER)).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("password123")).thenReturn("encoded");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> {
            UserEntity u = inv.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(jwtService.generateAccessToken(any(), anyString(), anyString(), any())).thenReturn("access-token");
        when(refreshTokenRepository.save(any(RefreshTokenEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new AuthDtos.RegisterRequest("new@example.com", "password123", "New User");
        var result = authService.register(request);

        assertThat(result.accessToken()).isEqualTo("access-token");
        assertThat(result.refreshToken()).isNotNull();
        verify(userRepository).save(any(UserEntity.class));
    }

    @Test
    @DisplayName("Регистрация: email уже занят")
    void register_emailAlreadyUsed() {
        when(userRepository.findByEmail("existing@example.com")).thenReturn(Optional.of(user));

        var request = new AuthDtos.RegisterRequest("existing@example.com", "pass", "Name");
        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Email already used");
    }

    @Test
    @DisplayName("Логин: успешный вход")
    void login_success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hashed")).thenReturn(true);
        when(jwtService.generateAccessToken(any(), anyString(), anyString(), any())).thenReturn("access");
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var request = new AuthDtos.LoginRequest("test@example.com", "password");
        var result = authService.login(request);

        assertThat(result.accessToken()).isEqualTo("access");
    }

    @Test
    @DisplayName("Логин: пользователь не найден")
    void login_userNotFound() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new AuthDtos.LoginRequest("unknown@example.com", "pass")))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    @DisplayName("Логин: неверный пароль")
    void login_invalidPassword() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new AuthDtos.LoginRequest("test@example.com", "wrong")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid credentials");
    }

    @Test
    @DisplayName("Refresh: просроченный токен")
    void refresh_expiredToken() {
        var token = new RefreshTokenEntity();
        token.setUser(user);
        token.setExpiresAt(OffsetDateTime.now().minusDays(1));
        when(refreshTokenRepository.findByToken("expired")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.refresh("expired"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Refresh token expired");
    }
}
