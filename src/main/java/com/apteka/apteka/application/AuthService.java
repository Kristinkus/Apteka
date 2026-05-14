package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.AuthDtos;
import com.apteka.apteka.domain.exception.BusinessException;
import com.apteka.apteka.domain.exception.NotFoundException;
import com.apteka.apteka.domain.model.RoleType;
import com.apteka.apteka.infrastructure.persistence.entity.RefreshTokenEntity;
import com.apteka.apteka.infrastructure.persistence.entity.UserEntity;
import com.apteka.apteka.infrastructure.persistence.repository.RefreshTokenRepository;
import com.apteka.apteka.infrastructure.persistence.repository.RoleRepository;
import com.apteka.apteka.infrastructure.persistence.repository.UserRepository;
import com.apteka.apteka.infrastructure.security.JwtService;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Сервис аутентификации: регистрация, вход по паролю, OAuth-пользователи, обновление refresh-токена и выпуск JWT.
 */
@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** Срок жизни refresh-токена в днях ({@code app.jwt.refresh-expiration-days}). */
    private final long refreshDays;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.jwt.refresh-expiration-days}") long refreshDays) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshDays = refreshDays;
    }

    /** Регистрация пользователя с ролью USER и сохранением хэша пароля. */
    @Transactional
    public AuthDtos.TokenResponse register(AuthDtos.RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new BusinessException("Email already used");
        }
        var user = new UserEntity();
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.getRoles().add(roleRepository.findByName(RoleType.USER).orElseThrow(() -> new NotFoundException("Role USER not found")));
        var saved = userRepository.save(user);
        return createTokens(saved);
    }

    /** Проверка email/пароля и выдача новой пары токенов. */
    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest request) {
        var user = userRepository.findByEmail(request.email()).orElseThrow(() -> new NotFoundException("User not found"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException("Invalid credentials");
        }
        return createTokens(user);
    }

    /**
     * Находит пользователя по email или создаёт нового с случайным «заглушечным» паролем и ролью USER.
     */
    @Transactional
    public AuthDtos.TokenResponse findOrCreateOAuthUser(String email, String fullName) {
        var user = userRepository.findByEmail(email).orElseGet(() -> {
            var newUser = new UserEntity();
            newUser.setEmail(email);
            newUser.setFullName(fullName != null && !fullName.isBlank() ? fullName : email);
            newUser.setPasswordHash(passwordEncoder.encode("oauth2-no-password-" + UUID.randomUUID()));
            newUser.getRoles().add(roleRepository.findByName(RoleType.USER).orElseThrow(() -> new NotFoundException("Role USER not found")));
            return userRepository.save(newUser);
        });
        return createTokens(user);
    }

    /** Валидация refresh-токена по БД и сроку действия; выдача новых access/refresh. */
    public AuthDtos.TokenResponse refresh(String refreshToken) {
        var token = refreshTokenRepository.findByToken(refreshToken).orElseThrow(() -> new NotFoundException("Refresh token not found"));
        if (token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new BusinessException("Refresh token expired");
        }
        return createTokens(token.getUser());
    }

    /** Формирует access JWT и сохраняет новый refresh-токен в таблице refresh-токенов. */
    private AuthDtos.TokenResponse createTokens(UserEntity user) {
        var roles = user.getRoles().stream().map(r -> r.getName().name()).toList();
        String access = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getFullName(), roles);
        String refresh = UUID.randomUUID().toString();
        var refreshEntity = new RefreshTokenEntity();
        refreshEntity.setToken(refresh);
        refreshEntity.setUser(user);
        refreshEntity.setExpiresAt(OffsetDateTime.now().plusDays(refreshDays));
        refreshTokenRepository.save(refreshEntity);
        return new AuthDtos.TokenResponse(access, refresh);
    }
}
