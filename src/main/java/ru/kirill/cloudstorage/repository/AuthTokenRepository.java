package ru.kirill.cloudstorage.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.kirill.cloudstorage.entity.AuthToken;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

    Optional<AuthToken> findByTokenAndActiveTrue(String token);
}
