package org.oldthank;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ParkingFeeCalculator {

    private ParkingFeeCalculator() {}

    public static ParkingFeeResult compute(ParkingRuleSet ruleSet, LocalDateTime entry, LocalDateTime exit) {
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

            RuleSlice slice = pickSliceForTime(ruleSet, dow, t);
            if (slice == null) {
                throw new IllegalStateException("该时间没有匹配到规则: " + cursor);
            }

            // 片段结束以“切片的 end”为准（跨天的凌晨头段会给出 08:00 这样的 end）
            LocalDateTime segEnd = LocalDateTime.of(date, slice.end());
            if (segEnd.isAfter(exit)) segEnd = exit;

            int rawMin = Math.toIntExact(Duration.between(cursor, segEnd).toMinutes());
            int freeUsed = Math.min(freePool, rawMin);
            int billMin = rawMin - freeUsed;
            freePool -= freeUsed;

            BigDecimal fee = billMin <= 0 ? BigDecimal.ZERO : chargeWithRule(billMin, slice.rule());

            segs.add(new SegmentDetail(
                    date, dow, t, segEnd.toLocalTime(),
                    rawMin, billMin, fee, slice.rule()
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
    
    /** 构造“某星期几”的当日有效切片（含本日规则 + 前一日跨天的头段） */
    private static List<RuleSlice> buildEffectiveSlicesForDay(ParkingRuleSet set, DayOfWeek dow) {
        List<RuleSlice> list = new ArrayList<>();

        // ① 本日规则：非跨天直接 [start,end)；跨天拆两段：[00:00,end) 与 [start,24:00)
        for (PeriodPricingRule r : set.rulesOf(dow)) {
            if (!r.isCrossDay()) {
                list.add(new RuleSlice(r, r.start(), r.end()));
            } else {
                if (r.end().isAfter(LocalTime.MIDNIGHT)) {
                    list.add(new RuleSlice(r, LocalTime.MIDNIGHT, r.end())); // 凌晨头段
                }
                list.add(new RuleSlice(r, r.start(), LocalTime.MIDNIGHT));   // 当晚段
            }
        }

        // ② 前一日的跨天规则：把其头段 [00:00, end) 也算到本日（冗余兜底，但安全）
        DayOfWeek prev = DayOfWeek.of(((dow.getValue() + 5) % 7) + 1);
        for (PeriodPricingRule r : set.rulesOf(prev)) {
            if (r.isCrossDay() && r.end().isAfter(LocalTime.MIDNIGHT)) {
                list.add(new RuleSlice(r, LocalTime.MIDNIGHT, r.end()));
            }
        }

        list.sort(Comparator.comparing(RuleSlice::start));
        return list;
    }


    /** 在当日有效切片里，为时刻 t 选择命中的切片（返回切片，包含 end 与 rule） */
    private static RuleSlice pickSliceForTime(ParkingRuleSet set, DayOfWeek dow, LocalTime t) {
        List<RuleSlice> slices = buildEffectiveSlicesForDay(set, dow);

        // 可选：检查是否有“裂缝”，方便定位配置问题
        LocalTime cursor = LocalTime.MIDNIGHT;
        for (RuleSlice s : slices) {
            if (s.start().isAfter(cursor)) {
                throw new IllegalStateException("当日规则存在空档: " + dow + " 在 " + cursor + " 到 " + s.start());
            }
            if (s.end().isAfter(cursor)) cursor = s.end();
        }

        for (RuleSlice s : slices) {
            if (!t.isBefore(s.start()) && t.isBefore(s.end())) return s; // 命中 [start, end)
        }
        return null;
    }
}
