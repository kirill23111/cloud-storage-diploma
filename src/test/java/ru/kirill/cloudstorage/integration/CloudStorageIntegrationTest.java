package ru.kirill.cloudstorage.integration;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CloudStorageIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("cloud_storage_test")
            .withUsername("cloud_user")
            .withPassword("cloud_password");

    private static final Path storageDir = createStorageDir();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.storage.location", () -> storageDir.toAbsolutePath().toString());
    }

    @AfterAll
    static void tearDownStorage() throws Exception {
        if (storageDir != null) {
            Files.walk(storageDir)
                    .sorted((left, right) -> right.compareTo(left))
                    .forEach(path -> path.toFile().delete());
        }
    }

    private static Path createStorageDir() {
        try {
            return Files.createTempDirectory("cloud-storage-it");
        } catch (Exception e) {
            throw new IllegalStateException("Unable to create temp storage directory", e);
        }
    }

    @Test
    void fullFileLifecycleShouldWork() throws Exception {
        String token = loginAndExtractToken();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "hello.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "hello cloud".getBytes()
        );

        mockMvc.perform(multipart("/file")
                        .file(file)
                        .param("filename", "hello.txt")
                        .header("auth-token", token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/list")
                        .header("auth-token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].filename").value("hello.txt"));

        mockMvc.perform(put("/file")
                        .header("auth-token", token)
                        .param("filename", "hello.txt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"filename":"renamed.txt"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/file")
                        .header("auth-token", token)
                        .param("filename", "renamed.txt"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_OCTET_STREAM_VALUE))
                .andExpect(content().bytes("hello cloud".getBytes()));

        mockMvc.perform(delete("/file")
                        .header("auth-token", token)
                        .param("filename", "renamed.txt"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/logout")
                        .header("auth-token", token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/list")
                        .header("auth-token", token))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndExtractToken() throws Exception {
        String response = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"test@mail.com","password":"secret"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.auth-token").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode node = objectMapper.readTree(response);
        return node.get("auth-token").asText();
    }
}
