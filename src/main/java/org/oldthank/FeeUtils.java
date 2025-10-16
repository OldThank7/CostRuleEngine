package org.oldthank;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class FeeUtils {
    private FeeUtils() {}

    public static BigDecimal money(BigDecimal x) {
        return x.setScale(2, RoundingMode.HALF_UP);
    }

    public static String pretty(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        if (h == 0) return m + "分";
        if (m == 0) return h + "小时";
        return h + "小时" + m + "分";
    }
}
