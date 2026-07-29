package com.example.ops.module.knowledge.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.result.Result;
import com.example.ops.module.knowledge.dto.AskQuestionDTO;
import com.example.ops.module.knowledge.service.KnowledgeService;
import com.example.ops.module.knowledge.vo.AiSuggestionVO;
import com.example.ops.module.knowledge.vo.DocumentVO;
import com.example.ops.module.knowledge.vo.KnowledgeFileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

import java.util.List;

@Tag(name = "AI 知识库")
@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @Operation(summary = "上传知识文档")
    @PostMapping("/documents")
    @PreAuthorize("hasAuthority('knowledge:manage')")
    @AuditLog(module = "AI 知识库", action = "上传文档")
    public Result<DocumentVO> upload(@RequestParam("file") MultipartFile file) {
        return Result.success(knowledgeService.upload(file));
    }

    @Operation(summary = "知识文档列表")
    @GetMapping("/documents")
    @PreAuthorize("hasAuthority('knowledge:query')")
    public Result<List<DocumentVO>> list() {
        return Result.success(knowledgeService.list());
    }

    @Operation(summary = "下载知识文档原件")
    @GetMapping("/documents/{docId}/download")
    @PreAuthorize("hasAuthority('knowledge:query')")
    public ResponseEntity<ByteArrayResource> download(@PathVariable String docId) {
        KnowledgeFileVO file = knowledgeService.download(docId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new ByteArrayResource(file.content()));
    }

    @Operation(summary = "删除知识文档")
    @DeleteMapping("/documents/{docId}")
    @PreAuthorize("hasAuthority('knowledge:manage')")
    @AuditLog(module = "AI 知识库", action = "删除文档")
    public Result<Void> delete(@PathVariable String docId) {
        knowledgeService.delete(docId);
        return Result.success();
    }

    @Operation(summary = "知识库问答")
    @PostMapping("/ask")
    @PreAuthorize("hasAuthority('knowledge:query')")
    @AuditLog(module = "AI 知识库", action = "问答")
    public Result<AiSuggestionVO> ask(@Valid @RequestBody AskQuestionDTO dto) {
        return Result.success(knowledgeService.ask(dto));
    }
}
