package com.example.ops.common.page;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class PageParam {
    @Min(1)
    private Integer page = 1;

    @Min(1)
    @Max(200)
    private Integer size = 10;

    public long offset() {
        return (long) (page - 1) * size;
    }
}
