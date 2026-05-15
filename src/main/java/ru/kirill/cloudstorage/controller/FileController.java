package ru.kirill.cloudstorage.controller;

import jakarta.validation.Valid;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import ru.kirill.cloudstorage.dto.FileInfoResponse;
import ru.kirill.cloudstorage.dto.RenameFileRequest;
import ru.kirill.cloudstorage.service.CurrentUserService;
import ru.kirill.cloudstorage.service.FileService;

@RestController
public class FileController {

    private final FileService fileService;
    private final CurrentUserService currentUserService;

    public FileController(FileService fileService, CurrentUserService currentUserService) {
        this.fileService = fileService;
        this.currentUserService = currentUserService;
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> upload(
            @RequestParam("filename") String filename,
            @RequestPart("file") MultipartFile file
    ) {
        fileService.upload(currentUserService.requireCurrentUserId(), filename, file);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/list")
    public ResponseEntity<List<FileInfoResponse>> list(@RequestParam(value = "limit", required = false) Integer limit) {
        return ResponseEntity.ok(fileService.list(currentUserService.requireCurrentUserId(), limit));
    }

    @GetMapping("/file")
    public ResponseEntity<byte[]> download(@RequestParam("filename") String filename) {
        FileService.DownloadedFile file = fileService.download(currentUserService.requireCurrentUserId(), filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(URLEncoder.encode(file.filename(), StandardCharsets.UTF_8), StandardCharsets.UTF_8)
                        .build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(file.content());
    }

    @DeleteMapping("/file")
    public ResponseEntity<Void> delete(@RequestParam("filename") String filename) {
        fileService.delete(currentUserService.requireCurrentUserId(), filename);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/file")
    public ResponseEntity<Void> rename(
            @RequestParam("filename") String filename,
            @Valid @RequestBody RenameFileRequest request
    ) {
        fileService.rename(currentUserService.requireCurrentUserId(), filename, request.name());
        return ResponseEntity.ok().build();
    }
}
