package org.oldthank;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.*;


public final class ParkingRuleSet {
    private final Map<DayOfWeek, List<PeriodPricingRule>> rulesByDow = new EnumMap<>(DayOfWeek.class);
    /** 全局免费时长（分钟） */
    private int freeMinutes;

    public ParkingRuleSet freeMinutes(int minutes) {
        this.freeMinutes = Math.max(0, minutes);
        return this;
    }
    public int freeMinutes() { return freeMinutes; }

    public ParkingRuleSet addRule(DayOfWeek dow, PeriodPricingRule rule) {
        rulesByDow.computeIfAbsent(dow, k -> new ArrayList<>()).add(rule);
        return this;
    }

    public List<PeriodPricingRule> rulesOf(DayOfWeek dow) {
        List<PeriodPricingRule> list = rulesByDow.getOrDefault(dow, Collections.emptyList());
        List<PeriodPricingRule> copy = new ArrayList<>(list);
        copy.sort(Comparator.comparing(PeriodPricingRule::start));
        return copy;
    }

    /** 可选：联调期用于校验是否 24h 覆盖（允许由上一日跨天规则补齐凌晨） */
    public void validate24hCoverage() {
        for (DayOfWeek d : DayOfWeek.values()) {
            List<TimeSpan> spans = new ArrayList<>();
            for (PeriodPricingRule r : rulesOf(d)) {
                if (r.isCrossDay()) {
                    spans.add(new TimeSpan(r.start(), LocalTime.MIDNIGHT));
                } else {
                    spans.add(new TimeSpan(r.start(), r.end()));
                }
            }
            spans.sort(Comparator.comparing(a -> a.start()));
            LocalTime cursor = LocalTime.MIDNIGHT;
            for (TimeSpan s : spans) {
                if (s.start().isAfter(cursor)) {
                    throw new IllegalStateException("规则不连续（有空档）: " + d + " 在 " + cursor + " 之后");
                }
                if (s.end().isAfter(cursor)) cursor = s.end();
            }
            // 允许当天未到24:00，由“前一日的跨天头段”补齐
        }
    }
}
