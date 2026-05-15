package ru.kirill.cloudstorage.controller;

import jakarta.validation.Valid;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import ru.kirill.cloudstorage.mapper.ApiMapper;
import ru.kirill.cloudstorage.service.CurrentUserService;
import ru.kirill.cloudstorage.service.FileService;

@RestController
public class FileController {

    private static final Logger log = LoggerFactory.getLogger(FileController.class);

    private final FileService fileService;
    private final CurrentUserService currentUserService;
    private final ApiMapper apiMapper;

    public FileController(FileService fileService, CurrentUserService currentUserService, ApiMapper apiMapper) {
        this.fileService = fileService;
        this.currentUserService = currentUserService;
        this.apiMapper = apiMapper;
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> upload(
            @RequestParam("filename") String filename,
            @RequestPart("file") MultipartFile file
    ) {
        log.info("Upload request received for file {}", filename);
        fileService.upload(currentUserService.requireCurrentUserId(), filename, file);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/list")
    public ResponseEntity<List<FileInfoResponse>> list(@RequestParam(value = "limit", required = false) Integer limit) {
        log.info("List files request received with limit {}", limit);
        return ResponseEntity.ok(apiMapper.toFileInfoResponses(fileService.list(currentUserService.requireCurrentUserId(), limit)));
    }

    @GetMapping("/file")
    public ResponseEntity<byte[]> download(@RequestParam("filename") String filename) {
        log.info("Download request received for file {}", filename);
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
        log.info("Delete request received for file {}", filename);
        fileService.delete(currentUserService.requireCurrentUserId(), filename);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/file")
    public ResponseEntity<Void> rename(
            @RequestParam("filename") String filename,
            @Valid @RequestBody RenameFileRequest request
    ) {
        log.info("Rename request received from {} to {}", filename, request.name());
        fileService.rename(currentUserService.requireCurrentUserId(), filename, request.name());
        return ResponseEntity.ok().build();
    }
}
