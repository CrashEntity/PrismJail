package dev.prismstudio.prismjail.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeText {
    private static final Pattern PART = Pattern.compile("(\\d+)([smhdSMHD])");

    private TimeText() {
    }

    public static long parseMillis(String input) {
        if (input == null || input.trim().isEmpty()) return -1L;
        Matcher matcher = PART.matcher(input.trim());
        int end = 0;
        long millis = 0L;
        while (matcher.find()) {
            if (matcher.start() != end) return -1L;
            long value;
            try {
                value = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException e) {
                return -1L;
            }
            String unit = matcher.group(2).toLowerCase(Locale.ROOT);
            if ("s".equals(unit)) millis += value * 1000L;
            if ("m".equals(unit)) millis += value * 60_000L;
            if ("h".equals(unit)) millis += value * 3_600_000L;
            if ("d".equals(unit)) millis += value * 86_400_000L;
            end = matcher.end();
        }
        return end == input.trim().length() && millis > 0L ? millis : -1L;
    }

    public static String format(long millis) {
        long seconds = Math.max(0L, (millis + 999L) / 1000L);
        long days = seconds / 86400L;
        seconds %= 86400L;
        long hours = seconds / 3600L;
        seconds %= 3600L;
        long minutes = seconds / 60L;
        seconds %= 60L;
        return days + "д " + hours + "ч " + minutes + "м " + seconds + "с";
    }
}
