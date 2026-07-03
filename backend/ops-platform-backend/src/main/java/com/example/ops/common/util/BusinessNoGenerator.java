package com.example.ops.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public final class BusinessNoGenerator {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private BusinessNoGenerator() {}

    public static String generate(String prefix) {
        return prefix + LocalDateTime.now().format(FMT)
                + "-" + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}
