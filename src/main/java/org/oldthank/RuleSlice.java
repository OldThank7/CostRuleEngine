package org.oldthank;

import java.time.LocalTime;

/**
 * 当天“有效切片”：已把跨天时段拆成当天的凌晨段与当晚段
 *
 * @param start 含
 * @param end   不含
 */
public record RuleSlice(PeriodPricingRule rule, LocalTime start, LocalTime end) {
}