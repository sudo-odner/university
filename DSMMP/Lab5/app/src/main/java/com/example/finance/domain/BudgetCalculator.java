package com.example.finance.domain;

import java.math.BigInteger;

public final class BudgetCalculator {
    public enum Level { NONE, NORMAL, WARNING, EXCEEDED }

    public static Level level(long spent, long limit, int threshold) {
        return level(BigInteger.valueOf(spent), limit, threshold);
    }

    public static Level level(BigInteger spent, long limit, int threshold) {
        if (limit <= 0) return Level.NONE;
        BigInteger cap = BigInteger.valueOf(limit);
        if (spent.compareTo(cap) > 0) return Level.EXCEEDED;
        if (spent.multiply(BigInteger.valueOf(100)).compareTo(cap.multiply(BigInteger.valueOf(threshold))) >= 0) {
            return Level.WARNING;
        }
        return Level.NORMAL;
    }

    public static long remaining(long spent, long limit) {
        return limit - spent;
    }

    private BudgetCalculator() {}
}
