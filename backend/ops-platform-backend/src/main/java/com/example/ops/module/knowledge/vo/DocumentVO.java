package com.example.ops.module.knowledge.vo;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocumentVO {
    @JsonAlias("doc_id")
    private String docId;
    private String title;
    @JsonAlias("file_name")
    private String fileName;
    @JsonAlias("file_type")
    private String fileType;
    @JsonAlias("chunk_count")
    private Integer chunkCount;
    private Long fileSize;
    private String storageProvider;
    @JsonAlias("created_at")
    private LocalDateTime createdAt;
}
