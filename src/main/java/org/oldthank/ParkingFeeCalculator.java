package org.oldthank;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ParkingFeeCalculator {

    private ParkingFeeCalculator() {}

    public static ParkingFeeResult compute(ParkingRuleSet ruleSet,
                                           LocalDateTime entry, LocalDateTime exit) {
        if (entry == null || exit == null) throw new IllegalArgumentException("入场/出场时间不能为空");
        if (!exit.isAfter(entry)) throw new IllegalArgumentException("出场时间必须晚于入场时间");

        int totalMinutes = Math.toIntExact(Duration.between(entry, exit).toMinutes());
        if (totalMinutes == 0) {
            return new ParkingFeeResult(false, 0, BigDecimal.ZERO,
                    Collections.emptyList(), Collections.emptyList());
        }

        final List<SegmentDetail> segs = new ArrayList<>();
        int freePool = ruleSet.freeMinutes();
        LocalDateTime cursor = entry;

        while (cursor.isBefore(exit)) {
            LocalDate date = cursor.toLocalDate();
            DayOfWeek dow = date.getDayOfWeek();
            LocalTime t = cursor.toLocalTime();

            PeriodPricingRule rule = findRuleForTime(ruleSet, dow, t);
            if (rule == null) throw new IllegalStateException("该时间没有匹配到规则: " + cursor);

            // 计算当前片段结束（exclusive），考虑跨天时段的“夜段到24:00 / 早段到end”
            LocalDateTime segEnd = endOfCurrentSlice(date, t, rule);
            if (segEnd.isAfter(exit)) segEnd = exit;

            int rawMin = Math.toIntExact(Duration.between(cursor, segEnd).toMinutes());
            int freeUsed = Math.min(freePool, rawMin);
            int billMin = rawMin - freeUsed;
            freePool -= freeUsed;

            BigDecimal fee = billMin <= 0 ? BigDecimal.ZERO : chargeWithRule(billMin, rule);

            segs.add(new SegmentDetail(
                    date, dow, t, segEnd.toLocalTime(), rawMin, billMin, fee, rule
            ));

            cursor = segEnd;
        }

        BigDecimal totalFee = segs.stream().map(SegmentDetail::fee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<LocalDate, List<SegmentDetail>> byDate = segs.stream()
                .collect(Collectors.groupingBy(SegmentDetail::date, LinkedHashMap::new, Collectors.toList()));

        List<DailyBreakdown> dailies = byDate.entrySet().stream()
                .map(e -> new DailyBreakdown(
                        e.getKey(),
                        e.getValue().stream().mapToInt(SegmentDetail::rawMinutes).sum(),
                        e.getValue().stream().map(SegmentDetail::fee).reduce(BigDecimal.ZERO, BigDecimal::add)))
                .sorted(Comparator.comparing(DailyBreakdown::date))
                .collect(Collectors.toList());

        boolean chargeable = totalFee.compareTo(BigDecimal.ZERO) > 0;
        return new ParkingFeeResult(chargeable, totalMinutes, totalFee, dailies, segs);
    }

    /** 片段结束时间（exclusive）：非跨天到 rule.end；跨天夜段到“次日00:00”，早段到“当日 rule.end” */
    private static LocalDateTime endOfCurrentSlice(LocalDate date, LocalTime t, PeriodPricingRule r) {
        if (!r.isCrossDay()) {
            return LocalDateTime.of(date, r.end());
        } else {
            if (t.isBefore(r.end())) {
                // 跨天规则的“次日凌晨头段”
                return LocalDateTime.of(date, r.end());
            } else {
                // 跨天规则的“当日夜段到 24:00”
                return LocalDateTime.of(date.plusDays(1), LocalTime.MIDNIGHT);
            }
        }
    }

    /** 按规则计算 billMin 分钟的费用（BigDecimal） */
    private static BigDecimal chargeWithRule(int billMin, PeriodPricingRule r) {
        BigDecimal fee = BigDecimal.ZERO;
        int remain = billMin;

        if (r.firstMinutes() > 0) {
            if (remain <= r.firstMinutes()) {
                return FeeUtils.money(r.firstFee());
            } else {
                fee = fee.add(r.firstFee());
                remain -= r.firstMinutes();
            }
        }
        int blocks = (int) Math.ceil(remain * 1.0 / r.stepMinutes());
        fee = fee.add(r.stepFee().multiply(BigDecimal.valueOf(blocks)));

        return FeeUtils.money(fee);
    }

    /** 在给定星期与“当天时间”下，找到匹配规则（含前一日跨天头段） */
    private static PeriodPricingRule findRuleForTime(ParkingRuleSet set, DayOfWeek dow, LocalTime t) {
        // 当日规则
        for (PeriodPricingRule r : set.rulesOf(dow)) {
            if (!r.isCrossDay()) {
                if (!t.isBefore(r.start()) && t.isBefore(r.end())) return r;
            } else {
                if (!t.isBefore(r.start())) return r; // 夜段
            }
        }
        // 前一日跨天到今日凌晨的“头段”
        DayOfWeek prev = DayOfWeek.of(((dow.getValue() + 5) % 7) + 1); // 安全求前一天
        for (PeriodPricingRule r : set.rulesOf(prev)) {
            if (r.isCrossDay() && t.isBefore(r.end())) return r;
        }
        return null;
    }
}
