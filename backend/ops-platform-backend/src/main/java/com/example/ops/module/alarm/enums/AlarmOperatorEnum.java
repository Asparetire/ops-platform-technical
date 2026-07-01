package com.example.ops.module.alarm.enums;

import java.math.BigDecimal;

public enum AlarmOperatorEnum {
    GT(">"),
    GE(">="),
    LT("<"),
    LE("<="),
    EQ("=="),
    NE("!=");

    private final String symbol;

    AlarmOperatorEnum(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public static AlarmOperatorEnum fromSymbol(String symbol) {
        for (AlarmOperatorEnum op : values()) {
            if (op.symbol.equals(symbol)) return op;
        }
        throw new IllegalArgumentException("不支持的运算符: " + symbol);
    }

    public boolean match(BigDecimal value, BigDecimal threshold) {
        int cmp = value.compareTo(threshold);
        return switch (this) {
            case GT -> cmp > 0;
            case GE -> cmp >= 0;
            case LT -> cmp < 0;
            case LE -> cmp <= 0;
            case EQ -> cmp == 0;
            case NE -> cmp != 0;
        };
    }
}
