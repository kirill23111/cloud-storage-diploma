package ru.kirill.cloudstorage.service;

import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.kirill.cloudstorage.entity.AppUser;
import ru.kirill.cloudstorage.entity.StoredFile;
import ru.kirill.cloudstorage.exception.DuplicateFileException;
import ru.kirill.cloudstorage.exception.NotFoundException;
import ru.kirill.cloudstorage.repository.AppUserRepository;
import ru.kirill.cloudstorage.repository.StoredFileRepository;

@Service
public class FileService {

    private static final Logger log = LoggerFactory.getLogger(FileService.class);

    private final StoredFileRepository storedFileRepository;
    private final AppUserRepository appUserRepository;
    private final StorageService storageService;

    public FileService(
            StoredFileRepository storedFileRepository,
            AppUserRepository appUserRepository,
            StorageService storageService
    ) {
        this.storedFileRepository = storedFileRepository;
        this.appUserRepository = appUserRepository;
        this.storageService = storageService;
    }

    @Transactional
    public void upload(Long userId, String filename, MultipartFile multipartFile) {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("Filename is required");
        }
        if (multipartFile == null || multipartFile.isEmpty()) {
            throw new IllegalArgumentException("File is required");
        }
        if (storedFileRepository.existsByOwnerIdAndFilename(userId, filename)) {
            throw new DuplicateFileException("File with this name already exists");
        }

        AppUser owner = appUserRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        try {
            String storagePath = storageService.store(multipartFile.getInputStream(), filename);
            StoredFile storedFile = new StoredFile();
            storedFile.setFilename(filename);
            storedFile.setSize(multipartFile.getSize());
            storedFile.setStoragePath(storagePath);
            storedFile.setOwner(owner);
            storedFileRepository.save(storedFile);
            log.info("File {} uploaded successfully for user {}", filename, userId);
        } catch (IOException e) {
            throw new IllegalArgumentException("Error reading uploaded file");
        }
    }

    @Transactional(readOnly = true)
    public List<FileInfo> list(Long userId, Integer limit) {
        if (limit != null && limit < 0) {
            throw new IllegalArgumentException("Limit must be greater than or equal to zero");
        }
        List<FileInfo> items = storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(userId).stream()
                .map(file -> new FileInfo(file.getFilename(), file.getSize()))
                .toList();
        log.info("Fetched {} files for user {}", items.size(), userId);
        if (limit == null || limit >= items.size()) {
            return items;
        }
        return items.subList(0, limit);
    }

    @Transactional(readOnly = true)
    public DownloadedFile download(Long userId, String filename) {
        StoredFile file = findUserFile(userId, filename);
        log.info("File {} downloaded for user {}", filename, userId);
        return new DownloadedFile(file.getFilename(), storageService.load(file.getStoragePath()));
    }

    @Transactional
    public void delete(Long userId, String filename) {
        StoredFile file = findUserFile(userId, filename);
        storageService.delete(file.getStoragePath());
        storedFileRepository.delete(file);
        log.info("File {} deleted for user {}", filename, userId);
    }

    @Transactional
    public void rename(Long userId, String filename, String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("New filename is required");
        }
        if (storedFileRepository.existsByOwnerIdAndFilename(userId, newName)) {
            throw new DuplicateFileException("File with this name already exists");
        }

        StoredFile file = findUserFile(userId, filename);
        file.setStoragePath(storageService.moveAndReturnNewPath(file.getStoragePath(), newName));
        file.setFilename(newName);
        log.info("File {} renamed to {} for user {}", filename, newName, userId);
    }

    private StoredFile findUserFile(Long userId, String filename) {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("Filename is required");
        }
        return storedFileRepository.findByOwnerIdAndFilename(userId, filename)
                .orElseThrow(() -> new NotFoundException("File not found"));
    }

    public record FileInfo(String filename, long size) {
    }

    public record DownloadedFile(String filename, byte[] content) {
    }
}
