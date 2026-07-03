package com.example.ops.module.knowledge.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocumentVO {
    @JsonProperty("doc_id")
    private String docId;
    private String title;
    @JsonProperty("file_name")
    private String fileName;
    @JsonProperty("file_type")
    private String fileType;
    @JsonProperty("chunk_count")
    private Integer chunkCount;
    @JsonProperty("created_at")
    private LocalDateTime createdAt;
}
