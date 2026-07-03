package com.example.ops.module.knowledge.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class AiSuggestionVO {
    private String answer;
    private List<Citation> citations;
    private String provider;

    @Data
    public static class Citation {
        @JsonProperty("doc_title")
        private String docTitle;
        @JsonProperty("chunk_text")
        private String chunkText;
        private Double score;
    }
}
