package com.example.ops.module.knowledge.vo;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.util.List;

@Data
public class AiSuggestionVO {
    private String answer;
    private List<Citation> citations;
    private String provider;

    @Data
    public static class Citation {
        @JsonAlias("doc_title")
        private String docTitle;
        @JsonAlias("chunk_text")
        private String chunkText;
        private Double score;
    }
}
