package com.aikb.repository;

import com.aikb.config.KnowledgeProperties;
import com.aikb.dto.FileInfo;
import com.aikb.exception.KnowledgeFileAlreadyExistsException;
import com.aikb.exception.KnowledgeFileNotFoundException;
import com.aikb.util.FileNameValidator;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Handles all disk I/O for the knowledge base .txt files using Java NIO.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class KnowledgeFileRepository {

    private final KnowledgeProperties properties;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    @PostConstruct
    public void init() throws IOException {
        Path base = Paths.get(properties.getBasePath());
        if (!Files.exists(base)) {
            Files.createDirectories(base);
            log.info("Created knowledge base directory at {}", base.toAbsolutePath());
        } else {
            log.info("Knowledge base directory ready at {}", base.toAbsolutePath());
        }
    }

    /**
     * List all .txt files in the knowledge base directory.
     */
    public List<FileInfo> listFiles() {
        Path base = Paths.get(properties.getBasePath());
        List<FileInfo> result = new ArrayList<>();
        try (Stream<Path> stream = Files.list(base)) {
            stream.filter(Files::isRegularFile)
                  .filter(p -> p.getFileName().toString().toLowerCase()
                          .endsWith(properties.getFileExtension()))
                  .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                  .forEach(p -> {
                      try {
                          result.add(FileInfo.builder()
                                  .name(p.getFileName().toString())
                                  .sizeBytes(Files.size(p))
                                  .lastModified(FORMATTER.format(
                                          Files.getLastModifiedTime(p).toInstant()))
                                  .build());
                      } catch (IOException e) {
                          log.warn("Failed to read metadata for {}", p, e);
                      }
                  });
        } catch (IOException e) {
            log.error("Failed to list knowledge files", e);
            throw new RuntimeException("Cannot list knowledge files", e);
        }
        return result;
    }

    /**
     * Read entire contents of a knowledge file.
     */
    public String readFile(String fileName) {
        String normalized = FileNameValidator.normalize(fileName);
        Path file = resolve(normalized);
        if (!Files.exists(file)) {
            throw new KnowledgeFileNotFoundException("File not found: " + normalized);
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("Failed to read file {}", normalized, e);
            throw new RuntimeException("Failed to read file: " + normalized, e);
        }
    }

    /**
     * Create a new file with optional initial content.
     */
    public FileInfo createFile(String fileName, String content) {
        String normalized = FileNameValidator.normalize(fileName);
        Path file = resolve(normalized);
        if (Files.exists(file)) {
            throw new KnowledgeFileAlreadyExistsException(
                    "File already exists: " + normalized);
        }
        try {
            String body = content == null ? "" : content;
            Files.writeString(
                    file,
                    body,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE);
            log.info("Created knowledge file {}", normalized);
            return FileInfo.builder()
                    .name(normalized)
                    .sizeBytes(Files.size(file))
                    .lastModified(FORMATTER.format(Instant.now()))
                    .build();
        } catch (IOException e) {
            log.error("Failed to create file {}", normalized, e);
            throw new RuntimeException("Failed to create file: " + normalized, e);
        }
    }

    /**
     * Append content to an existing file. Adds a newline between chunks.
     */
    public FileInfo appendContent(String fileName, String content) {
        String normalized = FileNameValidator.normalize(fileName);
        Path file = resolve(normalized);
        if (!Files.exists(file)) {
            throw new KnowledgeFileNotFoundException("File not found: " + normalized);
        }
        try {
            String toAppend = System.lineSeparator() + content;
            Files.writeString(
                    file,
                    toAppend,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND);
            log.info("Appended {} chars to {}", content.length(), normalized);
            return FileInfo.builder()
                    .name(normalized)
                    .sizeBytes(Files.size(file))
                    .lastModified(FORMATTER.format(Instant.now()))
                    .build();
        } catch (IOException e) {
            log.error("Failed to append to file {}", normalized, e);
            throw new RuntimeException("Failed to append to file: " + normalized, e);
        }
    }

    /**
     * Delete a knowledge file.
     */
    public void deleteFile(String fileName) {
        String normalized = FileNameValidator.normalize(fileName);
        Path file = resolve(normalized);
        if (!Files.exists(file)) {
            throw new KnowledgeFileNotFoundException("File not found: " + normalized);
        }
        try {
            Files.delete(file);
            log.info("Deleted knowledge file {}", normalized);
        } catch (IOException e) {
            log.error("Failed to delete file {}", normalized, e);
            throw new RuntimeException("Failed to delete file: " + normalized, e);
        }
    }

    /**
     * Check whether a file exists.
     */
    public boolean exists(String fileName) {
        String normalized = FileNameValidator.normalize(fileName);
        return Files.exists(resolve(normalized));
    }

    private Path resolve(String normalizedFileName) {
        return Paths.get(properties.getBasePath(), normalizedFileName).normalize();
    }
}
