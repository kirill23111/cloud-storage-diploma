package ru.kirill.cloudstorage.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import ru.kirill.cloudstorage.dto.FileInfoResponse;
import ru.kirill.cloudstorage.dto.LoginResponse;
import ru.kirill.cloudstorage.service.AuthService;
import ru.kirill.cloudstorage.service.FileService;

@Component
public class ApiMapper {

    public LoginResponse toLoginResponse(AuthService.AuthSession authSession) {
        return new LoginResponse(authSession.token());
    }

    public List<FileInfoResponse> toFileInfoResponses(List<FileService.FileInfo> files) {
        return files.stream()
                .map(file -> new FileInfoResponse(file.filename(), file.size()))
                .toList();
    }
}
