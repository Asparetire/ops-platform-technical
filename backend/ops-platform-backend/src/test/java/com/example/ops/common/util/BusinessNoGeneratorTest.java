package com.example.ops.common.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BusinessNoGeneratorTest {

    @Test
    void generate_matchesFormat() {
        String no = BusinessNoGenerator.generate("ALM-");
        assertTrue(no.matches("ALM-\\d{14}-\\d{6}"), "格式应为 ALM-yyyyMMddHHmmss-XXXXXX, 实际: " + no);
    }

    @Test
    void generate_respectsPrefix() {
        assertEquals("WO-", BusinessNoGenerator.generate("WO-").substring(0, 3));
        assertEquals("ALM-", BusinessNoGenerator.generate("ALM-").substring(0, 4));
    }

    @Test
    void generate_twoConsecutiveCallsDiffer() {
        String a = BusinessNoGenerator.generate("WO-");
        String b = BusinessNoGenerator.generate("WO-");
        assertNotEquals(a, b, "连续两次生成不应完全相同");
    }

    @Test
    void generate_batchUniqueness() {
        Set<String> set = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            set.add(BusinessNoGenerator.generate("ALM-"));
        }
        assertEquals(200, set.size(), "200 次生成应全部唯一");
    }
}
