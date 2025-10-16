package org.oldthank;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * @param start        时段开始（含）
 * @param end          时段结束（不含）；end <= start 表示跨天
 * @param firstMinutes 首段分钟（<=0 表示无首段）
 * @param firstFee     首段费用
 * @param stepMinutes  之后每 stepMinutes 分钟收取 stepFee（向上取整）
 */
public record PeriodPricingRule(LocalTime start, LocalTime end, int firstMinutes, BigDecimal firstFee, int stepMinutes,
                                BigDecimal stepFee) {
    public PeriodPricingRule(LocalTime start, LocalTime end,
                             int firstMinutes, BigDecimal firstFee,
                             int stepMinutes, BigDecimal stepFee) {
        if (start == null || end == null) throw new IllegalArgumentException("start/end 不能为空");
        if (stepMinutes <= 0) throw new IllegalArgumentException("stepMinutes 必须 > 0");
        if (firstMinutes < 0) throw new IllegalArgumentException("firstMinutes 不能 < 0");
        this.start = start;
        this.end = end;
        this.firstMinutes = firstMinutes;
        this.firstFee = firstFee == null ? BigDecimal.ZERO : firstFee;
        this.stepMinutes = stepMinutes;
        this.stepFee = stepFee == null ? BigDecimal.ZERO : stepFee;
    }

    public static PeriodPricingRule of(String start, String end,
                                       int firstMinutes, BigDecimal firstFee,
                                       int stepMinutes, BigDecimal stepFee) {
        return new PeriodPricingRule(
                LocalTime.parse(start), LocalTime.parse(end),
                firstMinutes, firstFee, stepMinutes, stepFee
        );
    }

    public boolean isCrossDay() {
        return !end.isAfter(start);
    }

    @Override
    public String toString() {
        return String.format("%s-%s [首:%d分/%s；后:%d分/%s]",
                start, end, firstMinutes, firstFee, stepMinutes, stepFee);
    }
}
