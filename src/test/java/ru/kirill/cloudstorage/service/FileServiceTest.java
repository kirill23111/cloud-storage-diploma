package ru.kirill.cloudstorage.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import ru.kirill.cloudstorage.dto.FileInfoResponse;
import ru.kirill.cloudstorage.entity.AppUser;
import ru.kirill.cloudstorage.entity.StoredFile;
import ru.kirill.cloudstorage.exception.BadRequestException;
import ru.kirill.cloudstorage.repository.AppUserRepository;
import ru.kirill.cloudstorage.repository.StoredFileRepository;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private StoredFileRepository storedFileRepository;
    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private StorageService storageService;

    @InjectMocks
    private FileService fileService;

    private AppUser user;

    @BeforeEach
    void setUp() {
        user = new AppUser();
        user.setId(10L);
        user.setLogin("user@mail.com");
        user.setPasswordHash("encoded");
    }

    @Test
    void uploadShouldPersistMetadataAfterSavingPhysicalFile() {
        MockMultipartFile multipartFile = new MockMultipartFile(
                "file",
                "hello.txt",
                "text/plain",
                "hello".getBytes()
        );
        when(storedFileRepository.existsByOwnerIdAndFilename(10L, "hello.txt")).thenReturn(false);
        when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
        when(storageService.store(any(), eq("hello.txt"))).thenReturn("C:/tmp/file.bin");

        fileService.upload(10L, "hello.txt", multipartFile);

        ArgumentCaptor<StoredFile> captor = ArgumentCaptor.forClass(StoredFile.class);
        verify(storedFileRepository).save(captor.capture());
        assertThat(captor.getValue().getStoragePath()).isEqualTo("C:/tmp/file.bin");
        assertThat(captor.getValue().getSize()).isEqualTo(5L);
    }

    @Test
    void listShouldApplyLimit() {
        StoredFile first = new StoredFile();
        first.setFilename("one.txt");
        first.setSize(1L);
        first.setOwner(user);
        first.setStoragePath("a");

        StoredFile second = new StoredFile();
        second.setFilename("two.txt");
        second.setSize(2L);
        second.setOwner(user);
        second.setStoragePath("b");

        when(storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(
                first,
                second
        ));

        List<FileInfoResponse> files = fileService.list(10L, 1);

        assertThat(files).containsExactly(new FileInfoResponse("one.txt", 1L));
    }

    @Test
    void renameShouldRejectDuplicateName() {
        when(storedFileRepository.existsByOwnerIdAndFilename(10L, "new.txt")).thenReturn(true);

        assertThatThrownBy(() -> fileService.rename(10L, "old.txt", "new.txt"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("File with this name already exists");

        verify(storageService, never()).moveAndReturnNewPath(any(), any());
    }

    @Test
    void deleteShouldRemoveFileFromDiskAndDatabase() {
        StoredFile file = new StoredFile();
        file.setFilename("doc.txt");
        file.setStoragePath("C:/tmp/doc.bin");
        file.setOwner(user);
        file.setSize(3L);
        when(storedFileRepository.findByOwnerIdAndFilename(10L, "doc.txt")).thenReturn(Optional.of(file));

        fileService.delete(10L, "doc.txt");

        verify(storageService).delete("C:/tmp/doc.bin");
        verify(storedFileRepository).delete(file);
    }
}
