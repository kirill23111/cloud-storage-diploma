package ru.kirill.cloudstorage.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import ru.kirill.cloudstorage.exception.UnauthorizedException;

@Service
public class CurrentUserService {

    public Long requireCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new UnauthorizedException("Unauthorized");
        }
        return (Long) authentication.getPrincipal();
    }
}
