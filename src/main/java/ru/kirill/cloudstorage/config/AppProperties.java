package ru.kirill.cloudstorage.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Storage storage, Cors cors, @Valid List<BootstrapUser> bootstrapUsers) {

    public AppProperties {
        storage = storage == null ? new Storage("./storage") : storage;
        cors = cors == null ? new Cors(List.of("http://localhost:8080", "http://localhost:8081")) : cors;
        bootstrapUsers = bootstrapUsers == null ? new ArrayList<>() : bootstrapUsers;
    }

    public record Storage(@NotBlank String location) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record BootstrapUser(@NotBlank String login, @NotBlank String password) {
    }
}
