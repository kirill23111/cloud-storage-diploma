package ru.kirill.cloudstorage.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.kirill.cloudstorage.dto.LoginRequest;
import ru.kirill.cloudstorage.dto.LoginResponse;
import ru.kirill.cloudstorage.entity.AppUser;
import ru.kirill.cloudstorage.entity.AuthToken;
import ru.kirill.cloudstorage.exception.BadRequestException;
import ru.kirill.cloudstorage.exception.UnauthorizedException;
import ru.kirill.cloudstorage.repository.AppUserRepository;
import ru.kirill.cloudstorage.repository.AuthTokenRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private AuthTokenRepository authTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private AppUser user;

    @BeforeEach
    void setUp() {
        user = new AppUser();
        user.setId(7L);
        user.setLogin("user@mail.com");
        user.setPasswordHash("encoded");
    }

    @Test
    void loginShouldReturnTokenForValidCredentials() {
        when(appUserRepository.findByLogin("user@mail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded")).thenReturn(true);
        when(authTokenRepository.save(any(AuthToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = authService.login(new LoginRequest("user@mail.com", "password"));

        assertThat(response.authToken()).isNotBlank();
        verify(authTokenRepository).save(any(AuthToken.class));
    }

    @Test
    void loginShouldThrowForInvalidPassword() {
        when(appUserRepository.findByLogin("user@mail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("user@mail.com", "wrong")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Bad credentials");
    }

    @Test
    void logoutShouldDeactivateToken() {
        AuthToken token = new AuthToken();
        token.setToken("token-value");
        token.setActive(true);
        token.setUser(user);
        when(authTokenRepository.findByTokenAndActiveTrue("token-value")).thenReturn(Optional.of(token));

        authService.logout("token-value");

        assertThat(token.isActive()).isFalse();
    }

    @Test
    void validateTokenShouldReturnUserId() {
        AuthToken token = new AuthToken();
        token.setToken("token-value");
        token.setActive(true);
        token.setUser(user);
        when(authTokenRepository.findByTokenAndActiveTrue("token-value")).thenReturn(Optional.of(token));

        Long userId = authService.validateToken("token-value");

        assertThat(userId).isEqualTo(7L);
    }

    @Test
    void validateTokenShouldThrowForUnknownToken() {
        when(authTokenRepository.findByTokenAndActiveTrue("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.validateToken("missing"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Unauthorized");
    }
}
