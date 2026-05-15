package ru.kirill.cloudstorage.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.kirill.cloudstorage.entity.StoredFile;

public interface StoredFileRepository extends JpaRepository<StoredFile, Long> {

    List<StoredFile> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    Optional<StoredFile> findByOwnerIdAndFilename(Long ownerId, String filename);

    boolean existsByOwnerIdAndFilename(Long ownerId, String filename);
}
