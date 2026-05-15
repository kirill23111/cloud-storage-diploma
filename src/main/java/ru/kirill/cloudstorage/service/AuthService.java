package ru.kirill.cloudstorage.service;

import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kirill.cloudstorage.dto.LoginRequest;
import ru.kirill.cloudstorage.dto.LoginResponse;
import ru.kirill.cloudstorage.entity.AppUser;
import ru.kirill.cloudstorage.entity.AuthToken;
import ru.kirill.cloudstorage.exception.BadRequestException;
import ru.kirill.cloudstorage.exception.UnauthorizedException;
import ru.kirill.cloudstorage.repository.AppUserRepository;
import ru.kirill.cloudstorage.repository.AuthTokenRepository;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final AuthTokenRepository authTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            AppUserRepository appUserRepository,
            AuthTokenRepository authTokenRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.authTokenRepository = authTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AppUser user = appUserRepository.findByLogin(request.login())
                .orElseThrow(() -> new BadRequestException("Bad credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadRequestException("Bad credentials");
        }

        String token = UUID.randomUUID().toString();
        AuthToken authToken = new AuthToken();
        authToken.setToken(token);
        authToken.setUser(user);
        authToken.setActive(true);
        authTokenRepository.save(authToken);
        return new LoginResponse(token);
    }

    @Transactional
    public void logout(String token) {
        AuthToken authToken = authTokenRepository.findByTokenAndActiveTrue(token)
                .orElseThrow(() -> new UnauthorizedException("Unauthorized"));
        authToken.setActive(false);
    }

    @Transactional(readOnly = true)
    public Long validateToken(String token) {
        return authTokenRepository.findByTokenAndActiveTrue(token)
                .map(authToken -> authToken.getUser().getId())
                .orElseThrow(() -> new UnauthorizedException("Unauthorized"));
    }
}
