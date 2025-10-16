package org.oldthank;

import java.math.BigDecimal;
import java.time.*;
import java.util.Arrays;
import java.util.List;

public class DemoMain {
    public static void main(String[] args) {
        ParkingRuleSet ruleSet = new ParkingRuleSet().freeMinutes(0); // 全局免费时长

        // 周一~周五（示例）
        List<DayOfWeek> workdays = Arrays.asList(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
        );
        for (DayOfWeek d : workdays) {
            ruleSet.addRule(d, PeriodPricingRule.of("00:00:00","08:00:00", 60, BigDecimal.valueOf(1), 60, BigDecimal.valueOf(1)));
            ruleSet.addRule(d, PeriodPricingRule.of("08:00:00","18:00:00", 60, BigDecimal.ZERO, 60, BigDecimal.ZERO));
            ruleSet.addRule(d, PeriodPricingRule.of("18:00:00","00:00:00", 60, BigDecimal.valueOf(1), 60, BigDecimal.valueOf(1)));
        }

        // 周六（示例：后续 6 元/60分）
        ruleSet.addRule(DayOfWeek.SATURDAY, PeriodPricingRule.of("00:00:00","08:00:00", 60, BigDecimal.ZERO, 60, BigDecimal.valueOf(6)));
        ruleSet.addRule(DayOfWeek.SATURDAY, PeriodPricingRule.of("08:00:01","18:00:00", 60, BigDecimal.ZERO, 60, BigDecimal.valueOf(6)));
        ruleSet.addRule(DayOfWeek.SATURDAY, PeriodPricingRule.of("18:00:01","00:00:00", 60, BigDecimal.ZERO, 60, BigDecimal.valueOf(6)));

        // 周日（示例：首段1元，之后0.5元/60分）
        BigDecimal HALF = new BigDecimal("0.5");
        ruleSet.addRule(DayOfWeek.SUNDAY, PeriodPricingRule.of("00:00:00","08:00:00", 60, BigDecimal.valueOf(1), 60, HALF));
        ruleSet.addRule(DayOfWeek.SUNDAY, PeriodPricingRule.of("08:00:01","18:00:00", 60, BigDecimal.valueOf(1), 60, HALF));
        ruleSet.addRule(DayOfWeek.SUNDAY, PeriodPricingRule.of("18:00:01","00:00:00", 60, BigDecimal.valueOf(1), 60, HALF));

        // 跨天示例：周六 21:30 -> 周日 09:20
        LocalDateTime in  = LocalDateTime.parse("2025-10-16T11:30:00");
        LocalDateTime out = LocalDateTime.parse("2025-10-17T09:20:00");

        ParkingFeeResult r = ParkingFeeCalculator.compute(ruleSet, in, out);

        System.out.println("== 总结果 ==");
        System.out.println("是否收费: " + r.chargeable);
        System.out.println("停车时长: " + r.durationPretty + "（" + r.totalMinutes + " 分）");
        System.out.println("总 金 额: " + r.totalFee + " 元");

        System.out.println("\n== 每日明细 ==");
        r.daily.forEach(System.out::println);

        System.out.println("\n== 分段明细 ==");
        r.segments.forEach(System.out::println);
    }
}
