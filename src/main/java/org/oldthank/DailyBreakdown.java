package org.oldthank;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyBreakdown(LocalDate date, int minutes, BigDecimal fee) {
    public DailyBreakdown(LocalDate date, int minutes, BigDecimal fee) {
        this.date = date;
        this.minutes = minutes;
        this.fee = FeeUtils.money(fee);
    }

    @Override
    public String toString() {
        return date + "  " + FeeUtils.pretty(minutes) + "  费用 " + fee;
    }
}
