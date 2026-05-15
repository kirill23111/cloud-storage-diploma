package ru.kirill.cloudstorage.service;

import java.io.IOException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.kirill.cloudstorage.dto.FileInfoResponse;
import ru.kirill.cloudstorage.entity.AppUser;
import ru.kirill.cloudstorage.entity.StoredFile;
import ru.kirill.cloudstorage.exception.BadRequestException;
import ru.kirill.cloudstorage.exception.NotFoundException;
import ru.kirill.cloudstorage.repository.AppUserRepository;
import ru.kirill.cloudstorage.repository.StoredFileRepository;

@Service
public class FileService {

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
            throw new BadRequestException("Filename is required");
        }
        if (multipartFile == null || multipartFile.isEmpty()) {
            throw new BadRequestException("File is required");
        }
        if (storedFileRepository.existsByOwnerIdAndFilename(userId, filename)) {
            throw new BadRequestException("File with this name already exists");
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
        } catch (IOException e) {
            throw new BadRequestException("Error reading uploaded file");
        }
    }

    @Transactional(readOnly = true)
    public List<FileInfoResponse> list(Long userId, Integer limit) {
        if (limit != null && limit < 0) {
            throw new BadRequestException("Limit must be greater than or equal to zero");
        }
        List<FileInfoResponse> items = storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(userId).stream()
                .map(file -> new FileInfoResponse(file.getFilename(), file.getSize()))
                .toList();
        if (limit == null || limit >= items.size()) {
            return items;
        }
        return items.subList(0, limit);
    }

    @Transactional(readOnly = true)
    public DownloadedFile download(Long userId, String filename) {
        StoredFile file = findUserFile(userId, filename);
        return new DownloadedFile(file.getFilename(), storageService.load(file.getStoragePath()));
    }

    @Transactional
    public void delete(Long userId, String filename) {
        StoredFile file = findUserFile(userId, filename);
        storageService.delete(file.getStoragePath());
        storedFileRepository.delete(file);
    }

    @Transactional
    public void rename(Long userId, String filename, String newName) {
        if (newName == null || newName.isBlank()) {
            throw new BadRequestException("New filename is required");
        }
        if (storedFileRepository.existsByOwnerIdAndFilename(userId, newName)) {
            throw new BadRequestException("File with this name already exists");
        }

        StoredFile file = findUserFile(userId, filename);
        file.setStoragePath(storageService.moveAndReturnNewPath(file.getStoragePath(), newName));
        file.setFilename(newName);
    }

    private StoredFile findUserFile(Long userId, String filename) {
        if (filename == null || filename.isBlank()) {
            throw new BadRequestException("Filename is required");
        }
        return storedFileRepository.findByOwnerIdAndFilename(userId, filename)
                .orElseThrow(() -> new NotFoundException("File not found"));
    }

    public record DownloadedFile(String filename, byte[] content) {
    }
}
