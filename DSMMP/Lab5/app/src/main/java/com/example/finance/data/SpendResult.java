package com.example.finance.data;

import com.example.finance.domain.BudgetCalculator;
import java.math.BigInteger;

public final class SpendResult {
    public final boolean saved;
    public final long monthStart;
    public final long limit;
    public final BigInteger spentBefore;
    public final BigInteger overage;
    public final BudgetCalculator.Level crossed;

    SpendResult(boolean saved, long monthStart, long limit, BigInteger spentBefore,
                BigInteger overage, BudgetCalculator.Level crossed) {
        this.saved = saved;
        this.monthStart = monthStart;
        this.limit = limit;
        this.spentBefore = spentBefore;
        this.overage = overage;
        this.crossed = crossed;
    }
}
