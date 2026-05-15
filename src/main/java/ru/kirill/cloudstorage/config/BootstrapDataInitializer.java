package ru.kirill.cloudstorage.config;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.kirill.cloudstorage.entity.AppUser;
import ru.kirill.cloudstorage.repository.AppUserRepository;
import ru.kirill.cloudstorage.service.StorageService;

@Component
public class BootstrapDataInitializer implements CommandLineRunner {

    private final AppProperties appProperties;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storageService;

    public BootstrapDataInitializer(
            AppProperties appProperties,
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            StorageService storageService
    ) {
        this.appProperties = appProperties;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.storageService = storageService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        storageService.ensureStorageDirectory();
        List<AppProperties.BootstrapUser> users = appProperties.bootstrapUsers();
        for (AppProperties.BootstrapUser bootstrapUser : users) {
            appUserRepository.findByLogin(bootstrapUser.login())
                    .orElseGet(() -> {
                        AppUser user = new AppUser();
                        user.setLogin(bootstrapUser.login());
                        user.setPasswordHash(passwordEncoder.encode(bootstrapUser.password()));
                        return appUserRepository.save(user);
                    });
        }
    }
}
