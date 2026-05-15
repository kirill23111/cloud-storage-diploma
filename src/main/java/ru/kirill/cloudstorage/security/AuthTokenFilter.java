package ru.kirill.cloudstorage.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import ru.kirill.cloudstorage.exception.UnauthorizedException;
import ru.kirill.cloudstorage.service.AuthService;

@Component
public class AuthTokenFilter extends OncePerRequestFilter {

    private final AuthService authService;
    private final HandlerExceptionResolver handlerExceptionResolver;

    public AuthTokenFilter(
            AuthService authService,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver
    ) {
        this.authService = authService;
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().endsWith("/login") || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String token = request.getHeader("auth-token");
            if (token == null || token.isBlank()) {
                throw new UnauthorizedException("Missing auth-token header");
            }

            // The provided Netology frontend sends "Bearer <token>" in auth-token.
            if (token.startsWith("Bearer ")) {
                token = token.substring("Bearer ".length()).trim();
            }

            Long userId = authService.validateToken(token);
            SecurityContextHolder.getContext().setAuthentication(new AuthTokenAuthentication(userId, token));
            filterChain.doFilter(request, response);
        } catch (Exception exception) {
            SecurityContextHolder.clearContext();
            handlerExceptionResolver.resolveException(request, response, null, exception);
        }
    }
}
