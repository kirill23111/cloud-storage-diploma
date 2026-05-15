package ru.kirill.cloudstorage.service;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kirill.cloudstorage.entity.AppUser;
import ru.kirill.cloudstorage.entity.AuthToken;
import ru.kirill.cloudstorage.exception.InvalidCredentialsException;
import ru.kirill.cloudstorage.exception.UnauthorizedException;
import ru.kirill.cloudstorage.repository.AppUserRepository;
import ru.kirill.cloudstorage.repository.AuthTokenRepository;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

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
    public AuthSession login(String login, String password) {
        AppUser user = appUserRepository.findByLogin(login)
                .orElseThrow(() -> new InvalidCredentialsException("Bad credentials"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidCredentialsException("Bad credentials");
        }

        String token = UUID.randomUUID().toString();
        AuthToken authToken = new AuthToken();
        authToken.setToken(token);
        authToken.setUser(user);
        authToken.setActive(true);
        authTokenRepository.save(authToken);
        log.info("User {} authenticated successfully", login);
        return new AuthSession(token);
    }

    @Transactional
    public void logout(String token) {
        AuthToken authToken = authTokenRepository.findByTokenAndActiveTrue(token)
                .orElseThrow(() -> new UnauthorizedException("Unauthorized"));
        authToken.setActive(false);
        log.info("Token successfully deactivated");
    }

    @Transactional(readOnly = true)
    public Long validateToken(String token) {
        return authTokenRepository.findByTokenAndActiveTrue(token)
                .map(authToken -> authToken.getUser().getId())
                .orElseThrow(() -> new UnauthorizedException("Unauthorized"));
    }

    public record AuthSession(String token) {
    }
}
