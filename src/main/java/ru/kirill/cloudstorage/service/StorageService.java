package ru.kirill.cloudstorage.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.stereotype.Service;
import ru.kirill.cloudstorage.config.AppProperties;
import ru.kirill.cloudstorage.exception.StorageOperationException;

@Service
public class StorageService {

    private final Path storageRoot;

    public StorageService(AppProperties appProperties) {
        this.storageRoot = Path.of(appProperties.storage().location()).toAbsolutePath().normalize();
    }

    public void ensureStorageDirectory() {
        try {
            Files.createDirectories(storageRoot);
        } catch (IOException e) {
            throw new StorageOperationException("Unable to initialize storage directory", e);
        }
    }

    public String store(InputStream inputStream, String originalFilename) {
        ensureStorageDirectory();
        String safeName = sanitizeFilename(originalFilename);
        String storageFileName = UUID.randomUUID() + "_" + safeName;
        Path target = storageRoot.resolve(storageFileName);
        try (InputStream data = inputStream) {
            Files.copy(data, target, StandardCopyOption.REPLACE_EXISTING);
            return target.toString();
        } catch (IOException e) {
            throw new StorageOperationException("Error saving file", e);
        }
    }

    public byte[] load(String storagePath) {
        try {
            return Files.readAllBytes(Path.of(storagePath));
        } catch (IOException e) {
            throw new StorageOperationException("Error reading file", e);
        }
    }

    public String moveAndReturnNewPath(String oldStoragePath, String newLogicalFilename) {
        Path oldPath = Path.of(oldStoragePath);
        String storageFileName = UUID.randomUUID() + "_" + sanitizeFilename(newLogicalFilename);
        Path newPath = oldPath.getParent().resolve(storageFileName);
        try {
            Files.move(oldPath, newPath);
            return newPath.toString();
        } catch (IOException e) {
            throw new StorageOperationException("Error renaming file on disk", e);
        }
    }

    public void delete(String storagePath) {
        try {
            Files.deleteIfExists(Path.of(storagePath));
        } catch (IOException e) {
            throw new StorageOperationException("Error deleting file from disk", e);
        }
    }

    private String sanitizeFilename(String filename) {
        return filename.replace("\\", "_").replace("/", "_").trim();
    }
}
