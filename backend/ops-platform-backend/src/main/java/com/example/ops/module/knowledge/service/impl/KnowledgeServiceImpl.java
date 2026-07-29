package com.example.ops.module.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ops.common.event.EventTypes;
import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.result.ResultCode;
import com.example.ops.common.storage.ObjectStorageService;
import com.example.ops.module.event.service.OutboxEventService;
import com.example.ops.module.knowledge.dto.AskQuestionDTO;
import com.example.ops.module.knowledge.entity.KnowledgeDocument;
import com.example.ops.module.knowledge.mapper.KnowledgeDocumentMapper;
import com.example.ops.module.knowledge.service.KnowledgeService;
import com.example.ops.module.knowledge.vo.AiSuggestionVO;
import com.example.ops.module.knowledge.vo.DocumentVO;
import com.example.ops.module.knowledge.vo.KnowledgeFileVO;
import com.example.ops.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {

    private static final Set<String> ALLOWED_TYPES = Set.of("pdf", "md", "markdown", "txt");
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

    private final RestTemplate restTemplate;
    private final ObjectStorageService objectStorageService;
    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final OutboxEventService outboxEventService;

    @Value("${ops.ai.service-url:http://localhost:8001}")
    private String aiServiceUrl;

    @Override
    @Transactional
    public DocumentVO upload(MultipartFile file) {
        validate(file);
        String fileName = safeFileName(file.getOriginalFilename());
        String fileType = extension(fileName);
        String objectName = buildObjectName(fileType);
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件读取失败: " + e.getMessage());
        }

        objectStorageService.put(objectName, content, file.getContentType());
        DocumentVO aiDocument = null;
        try {
            aiDocument = uploadToAi(fileName, content);
            KnowledgeDocument document = new KnowledgeDocument();
            document.setDocId(aiDocument.getDocId());
            document.setTitle(aiDocument.getTitle());
            document.setFileName(fileName);
            document.setFileType(fileType);
            document.setObjectName(objectName);
            document.setFileSize((long) content.length);
            document.setChunkCount(aiDocument.getChunkCount());
            document.setUploadedBy(SecurityUtils.currentUserId());
            knowledgeDocumentMapper.insert(document);
            outboxEventService.append(EventTypes.KNOWLEDGE_DOCUMENT_UPLOADED,
                    "KnowledgeDocument", document.getDocId(), Map.of(
                            "fileName", fileName,
                            "fileType", fileType,
                            "fileSize", content.length));
            return toVO(document);
        } catch (RuntimeException e) {
            if (aiDocument != null && aiDocument.getDocId() != null) {
                deleteFromAiQuietly(aiDocument.getDocId());
            }
            deleteObjectQuietly(objectName);
            throw e;
        }
    }

    @Override
    public List<DocumentVO> list() {
        return knowledgeDocumentMapper.selectList(
                        new LambdaQueryWrapper<KnowledgeDocument>()
                                .orderByDesc(KnowledgeDocument::getCreatedAt))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public boolean delete(String docId) {
        KnowledgeDocument document = knowledgeDocumentMapper.selectById(docId);
        if (document == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识文档不存在");
        }
        deleteFromAi(docId);
        objectStorageService.delete(document.getObjectName());
        knowledgeDocumentMapper.deleteById(docId);
        outboxEventService.append(EventTypes.KNOWLEDGE_DOCUMENT_DELETED,
                "KnowledgeDocument", docId, Map.of("fileName", document.getFileName()));
        return true;
    }

    @Override
    public KnowledgeFileVO download(String docId) {
        KnowledgeDocument document = knowledgeDocumentMapper.selectById(docId);
        if (document == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识文档不存在");
        }
        byte[] content = objectStorageService.get(document.getObjectName());
        return new KnowledgeFileVO(document.getFileName(), contentType(document.getFileType()), content);
    }

    @Override
    public AiSuggestionVO ask(AskQuestionDTO dto) {
        String url = aiServiceUrl + "/api/knowledge/ask";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> aiRequest = new java.util.HashMap<>();
            aiRequest.put("question", dto.getQuestion());
            aiRequest.put("context", dto.getContext());
            aiRequest.put("top_k", dto.getTopK() == null ? 5 : dto.getTopK());
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(aiRequest, headers);
            ResponseEntity<AiSuggestionVO> response = restTemplate.postForEntity(url, request, AiSuggestionVO.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new BusinessException(ResultCode.BAD_GATEWAY,
                        "AI 服务问答失败: " + response.getStatusCode());
            }
            return response.getBody();
        } catch (RestClientException e) {
            log.error("AI 服务调用失败", e);
            AiSuggestionVO fallback = new AiSuggestionVO();
            fallback.setAnswer("AI 服务暂时不可用: " + e.getMessage());
            fallback.setCitations(Collections.emptyList());
            return fallback;
        }
    }

    private DocumentVO uploadToAi(String fileName, byte[] content) {
        String url = aiServiceUrl + "/api/knowledge/documents";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            ByteArrayResource resource = new ByteArrayResource(content) {
                @Override
                public String getFilename() {
                    return fileName;
                }
            };
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);
            ResponseEntity<DocumentVO> response = restTemplate.postForEntity(
                    url, new HttpEntity<>(body, headers), DocumentVO.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new BusinessException(ResultCode.BAD_GATEWAY,
                        "AI 服务上传失败: " + response.getStatusCode());
            }
            return response.getBody();
        } catch (RestClientException e) {
            log.error("AI 服务上传失败", e);
            throw new BusinessException(ResultCode.BAD_GATEWAY, "AI 服务不可用: " + e.getMessage());
        }
    }

    private void deleteFromAi(String docId) {
        try {
            restTemplate.delete(aiServiceUrl + "/api/knowledge/documents/" + docId);
        } catch (RestClientException e) {
            log.error("AI 服务删除文档失败, docId={}", docId, e);
            throw new BusinessException(ResultCode.BAD_GATEWAY, "AI 服务删除文档失败: " + e.getMessage());
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件不能超过 20MB");
        }
        String ext = extension(safeFileName(file.getOriginalFilename()));
        if (!ALLOWED_TYPES.contains(ext)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅支持 PDF/Markdown/TXT 文档");
        }
    }

    private String safeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件名为空");
        }
        String normalized = originalName.replace('\\', '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String buildObjectName(String extension) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        return "knowledge/" + date + "/" + UUID.randomUUID() + "." + extension;
    }

    private String contentType(String fileType) {
        return switch (fileType) {
            case "pdf" -> MediaType.APPLICATION_PDF_VALUE;
            case "md", "markdown" -> "text/markdown;charset=UTF-8";
            case "txt" -> "text/plain;charset=UTF-8";
            default -> MediaType.APPLICATION_OCTET_STREAM_VALUE;
        };
    }

    private DocumentVO toVO(KnowledgeDocument document) {
        DocumentVO vo = new DocumentVO();
        BeanUtils.copyProperties(document, vo);
        vo.setStorageProvider("MINIO");
        return vo;
    }

    private void deleteObjectQuietly(String objectName) {
        try {
            objectStorageService.delete(objectName);
        } catch (Exception cleanupError) {
            log.warn("补偿删除 MinIO 文件失败, object={}", objectName, cleanupError);
        }
    }

    private void deleteFromAiQuietly(String docId) {
        try {
            restTemplate.delete(aiServiceUrl + "/api/knowledge/documents/" + docId);
        } catch (Exception cleanupError) {
            log.warn("补偿删除 AI 文档索引失败, docId={}", docId, cleanupError);
        }
    }
}
