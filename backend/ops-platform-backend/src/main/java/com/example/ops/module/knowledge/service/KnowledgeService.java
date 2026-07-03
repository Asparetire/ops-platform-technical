package com.example.ops.module.knowledge.service;

import com.example.ops.module.knowledge.dto.AskQuestionDTO;
import com.example.ops.module.knowledge.vo.AiSuggestionVO;
import com.example.ops.module.knowledge.vo.DocumentVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface KnowledgeService {

    DocumentVO upload(MultipartFile file);

    List<DocumentVO> list();

    boolean delete(String docId);

    AiSuggestionVO ask(AskQuestionDTO dto);
}
