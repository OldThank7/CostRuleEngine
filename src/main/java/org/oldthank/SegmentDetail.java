package org.oldthank;

import java.math.BigDecimal;
import java.time.*;

/**
 * @param segStart       当日时间（含）
 * @param segEnd         当日时间（不含）
 * @param rawMinutes     原始片段分钟
 * @param chargedMinutes 抵扣免费后计费分钟
 * @param fee            该片段费用（保留两位）
 */
public record SegmentDetail(LocalDate date, DayOfWeek dow, LocalTime segStart, LocalTime segEnd, int rawMinutes,
                            int chargedMinutes, BigDecimal fee, PeriodPricingRule rule) {
    public SegmentDetail(LocalDate date, DayOfWeek dow, LocalTime segStart, LocalTime segEnd,
                         int rawMinutes, int chargedMinutes, BigDecimal fee, PeriodPricingRule rule) {
        this.date = date;
        this.dow = dow;
        this.segStart = segStart;
        this.segEnd = segEnd;
        this.rawMinutes = rawMinutes;
        this.chargedMinutes = chargedMinutes;
        this.fee = FeeUtils.money(fee);
        this.rule = rule;
    }

    @Override
    public String toString() {
        return String.format(
                "[日期:%s 星期:%s 时间段:%s-%s] 原始时长:%d分钟, 计费时长:%d分钟, 金额:%s元, 适用规则:%s",
                date, dow, segStart, segEnd, rawMinutes, chargedMinutes, fee, rule
        );
    }

}
