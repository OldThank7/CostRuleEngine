package org.oldthank;

import java.math.BigDecimal;
import java.util.List;

public final class ParkingFeeResult {
    public final boolean chargeable;
    public final int totalMinutes;
    public final BigDecimal totalFee;
    public final String durationPretty;
    public final List<DailyBreakdown> daily;
    public final List<SegmentDetail> segments;

    public ParkingFeeResult(boolean chargeable, int totalMinutes, BigDecimal totalFee,
                            List<DailyBreakdown> daily, List<SegmentDetail> segments) {
        this.chargeable = chargeable;
        this.totalMinutes = totalMinutes;
        this.totalFee = FeeUtils.money(totalFee);
        this.durationPretty = FeeUtils.pretty(totalMinutes);
        this.daily = daily;
        this.segments = segments;
    }

    @Override
    public String toString() {
        return "ParkingFeeResult{chargeable=" + chargeable +
                ", totalMinutes=" + totalMinutes +
                ", totalFee=" + totalFee +
                ", duration=" + durationPretty +
                ", days=" + daily.size() +
                ", segs=" + segments.size() + "}";
    }
}
