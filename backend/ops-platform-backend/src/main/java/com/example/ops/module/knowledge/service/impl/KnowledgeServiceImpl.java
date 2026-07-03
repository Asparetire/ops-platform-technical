package com.example.ops.module.knowledge.service.impl;

import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.knowledge.dto.AskQuestionDTO;
import com.example.ops.module.knowledge.service.KnowledgeService;
import com.example.ops.module.knowledge.vo.AiSuggestionVO;
import com.example.ops.module.knowledge.vo.DocumentVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {

    private final RestTemplate restTemplate;

    @Value("${ops.ai.service-url:http://localhost:8001}")
    private String aiServiceUrl;

    @Override
    public DocumentVO upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件为空");
        }
        String url = aiServiceUrl + "/api/knowledge/documents";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", fileResource);

            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<DocumentVO> resp = restTemplate.postForEntity(url, request, DocumentVO.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                throw new BusinessException(ResultCode.BAD_GATEWAY, "AI 服务上传失败: " + resp.getStatusCode());
            }
            return resp.getBody();
        } catch (IOException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件读取失败: " + e.getMessage());
        } catch (RestClientException e) {
            log.error("AI 服务调用失败", e);
            throw new BusinessException(ResultCode.BAD_GATEWAY, "AI 服务不可用: " + e.getMessage());
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<DocumentVO> list() {
        String url = aiServiceUrl + "/api/knowledge/documents";
        try {
            ResponseEntity<DocumentVO[]> resp = restTemplate.getForEntity(url, DocumentVO[].class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return Collections.emptyList();
            }
            return Arrays.asList(resp.getBody());
        } catch (RestClientException e) {
            log.error("AI 服务调用失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public boolean delete(String docId) {
        String url = aiServiceUrl + "/api/knowledge/documents/" + docId;
        try {
            restTemplate.delete(url);
            return true;
        } catch (RestClientException e) {
            log.error("AI 服务调用失败", e);
            return false;
        }
    }

    @Override
    public AiSuggestionVO ask(AskQuestionDTO dto) {
        String url = aiServiceUrl + "/api/knowledge/ask";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<AskQuestionDTO> request = new HttpEntity<>(dto, headers);
            ResponseEntity<AiSuggestionVO> resp = restTemplate.postForEntity(url, request, AiSuggestionVO.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                throw new BusinessException(ResultCode.BAD_GATEWAY, "AI 服务问答失败: " + resp.getStatusCode());
            }
            return resp.getBody();
        } catch (RestClientException e) {
            log.error("AI 服务调用失败", e);
            AiSuggestionVO vo = new AiSuggestionVO();
            vo.setAnswer("AI 服务暂时不可用: " + e.getMessage());
            vo.setCitations(Collections.emptyList());
            vo.setProvider(null);
            return vo;
        }
    }
}
