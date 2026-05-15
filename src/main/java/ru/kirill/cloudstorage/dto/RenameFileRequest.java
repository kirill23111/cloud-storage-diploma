package ru.kirill.cloudstorage.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;

public record RenameFileRequest(@NotBlank @JsonAlias({"name", "filename"}) String name) {
}
