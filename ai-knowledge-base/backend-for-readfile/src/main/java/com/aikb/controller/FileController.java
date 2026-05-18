package com.aikb.controller;

import com.aikb.dto.ApiResponse;
import com.aikb.dto.AppendContentRequest;
import com.aikb.dto.CreateFileRequest;
import com.aikb.dto.FileInfo;
import com.aikb.service.KnowledgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final KnowledgeService knowledgeService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<FileInfo>>> listFiles() {
        log.info("GET /api/files");
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.getAllFiles()));
    }

    @GetMapping("/{fileName}")
    public ResponseEntity<ApiResponse<Map<String, String>>> readFile(@PathVariable String fileName) {
        log.info("GET /api/files/{}", fileName);
        String content = knowledgeService.getFileContent(fileName);
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("fileName", fileName, "content", content)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FileInfo>> createFile(@Valid @RequestBody CreateFileRequest request) {
        log.info("POST /api/files - name={}", request.getFileName());
        FileInfo info = knowledgeService.createFile(request.getFileName(), request.getContent());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("File created successfully", info));
    }

    @PutMapping("/{fileName}/append")
    public ResponseEntity<ApiResponse<FileInfo>> appendContent(
            @PathVariable String fileName,
            @Valid @RequestBody AppendContentRequest request) {
        log.info("PUT /api/files/{}/append", fileName);
        FileInfo info = knowledgeService.appendContent(fileName, request.getContent());
        return ResponseEntity.ok(ApiResponse.success("Content appended", info));
    }

    @DeleteMapping("/{fileName}")
    public ResponseEntity<ApiResponse<Void>> deleteFile(@PathVariable String fileName) {
        log.info("DELETE /api/files/{}", fileName);
        knowledgeService.deleteFile(fileName);
        return ResponseEntity.ok(ApiResponse.success("File deleted", null));
    }
}
