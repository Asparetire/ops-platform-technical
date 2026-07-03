package com.example.ops.module.alarm.enums;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class AlarmOperatorEnumTest {

    private static BigDecimal v(double d) { return BigDecimal.valueOf(d); }

    @Test
    void match_greaterThan() {
        assertTrue(AlarmOperatorEnum.GT.match(v(90), v(85)));
        assertFalse(AlarmOperatorEnum.GT.match(v(85), v(85)));
        assertFalse(AlarmOperatorEnum.GT.match(v(80), v(85)));
    }

    @Test
    void match_greaterOrEqual() {
        assertTrue(AlarmOperatorEnum.GE.match(v(90), v(85)));
        assertTrue(AlarmOperatorEnum.GE.match(v(85), v(85)));
        assertFalse(AlarmOperatorEnum.GE.match(v(80), v(85)));
    }

    @Test
    void match_lessThan() {
        assertTrue(AlarmOperatorEnum.LT.match(v(185), v(190)));
        assertFalse(AlarmOperatorEnum.LT.match(v(190), v(190)));
        assertFalse(AlarmOperatorEnum.LT.match(v(195), v(190)));
    }

    @Test
    void match_lessOrEqual() {
        assertTrue(AlarmOperatorEnum.LE.match(v(185), v(190)));
        assertTrue(AlarmOperatorEnum.LE.match(v(190), v(190)));
        assertFalse(AlarmOperatorEnum.LE.match(v(195), v(190)));
    }

    @Test
    void match_equal() {
        assertTrue(AlarmOperatorEnum.EQ.match(v(85), v(85)));
        assertFalse(AlarmOperatorEnum.EQ.match(v(86), v(85)));
    }

    @Test
    void match_notEqual() {
        assertTrue(AlarmOperatorEnum.NE.match(v(86), v(85)));
        assertFalse(AlarmOperatorEnum.NE.match(v(85), v(85)));
    }

    @Test
    void fromSymbol_validSymbols() {
        assertEquals(AlarmOperatorEnum.GT, AlarmOperatorEnum.fromSymbol(">"));
        assertEquals(AlarmOperatorEnum.GE, AlarmOperatorEnum.fromSymbol(">="));
        assertEquals(AlarmOperatorEnum.LT, AlarmOperatorEnum.fromSymbol("<"));
        assertEquals(AlarmOperatorEnum.LE, AlarmOperatorEnum.fromSymbol("<="));
        assertEquals(AlarmOperatorEnum.EQ, AlarmOperatorEnum.fromSymbol("=="));
        assertEquals(AlarmOperatorEnum.NE, AlarmOperatorEnum.fromSymbol("!="));
    }

    @Test
    void fromSymbol_invalidSymbolThrows() {
        assertThrows(IllegalArgumentException.class, () -> AlarmOperatorEnum.fromSymbol("~"));
        assertThrows(IllegalArgumentException.class, () -> AlarmOperatorEnum.fromSymbol(""));
        assertThrows(IllegalArgumentException.class, () -> AlarmOperatorEnum.fromSymbol(null));
    }

    @Test
    void match_decimalPrecision() {
        // 验证 BigDecimal 比较不丢失精度
        assertTrue(AlarmOperatorEnum.GT.match(v(92.30), v(85)));
        assertTrue(AlarmOperatorEnum.LT.match(v(185.00), v(190)));
    }
}
