package com.example.finance.domain;
import org.junit.Test; import static org.junit.Assert.*;
public class BudgetCalculatorTest { @Test public void levels(){assertEquals(BudgetCalculator.Level.NONE,BudgetCalculator.level(10,0,80)); assertEquals(BudgetCalculator.Level.NORMAL,BudgetCalculator.level(79,100,80)); assertEquals(BudgetCalculator.Level.WARNING,BudgetCalculator.level(80,100,80)); assertEquals(BudgetCalculator.Level.EXCEEDED,BudgetCalculator.level(101,100,80)); assertEquals(-1,BudgetCalculator.remaining(101,100));}
    @org.junit.Test public void comparesLargeAmountsWithoutRoundingToTheWarningThreshold() {
        long limit = 9_000_000_000_000_000_000L;
        long threshold = 7_200_000_000_000_000_000L;
        org.junit.Assert.assertEquals(BudgetCalculator.Level.NORMAL,
                BudgetCalculator.level(threshold - 1, limit, 80));
        org.junit.Assert.assertEquals(BudgetCalculator.Level.WARNING,
                BudgetCalculator.level(threshold, limit, 80));
    }
}
