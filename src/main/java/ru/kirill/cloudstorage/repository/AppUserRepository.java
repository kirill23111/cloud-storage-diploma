package ru.kirill.cloudstorage.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.kirill.cloudstorage.entity.AppUser;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByLogin(String login);
}
