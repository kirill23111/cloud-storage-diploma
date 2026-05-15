package ru.kirill.cloudstorage.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import ru.kirill.cloudstorage.dto.LoginRequest;
import ru.kirill.cloudstorage.dto.LoginResponse;
import ru.kirill.cloudstorage.mapper.ApiMapper;
import ru.kirill.cloudstorage.service.AuthService;

@RestController
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final ApiMapper apiMapper;

    public AuthController(AuthService authService, ApiMapper apiMapper) {
        this.authService = authService;
        this.apiMapper = apiMapper;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login request received for user {}", request.login());
        return ResponseEntity.ok(apiMapper.toLoginResponse(authService.login(request.login(), request.password())));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("auth-token") String token) {
        log.info("Logout request received");
        authService.logout(token);
        return ResponseEntity.ok().build();
    }
}
