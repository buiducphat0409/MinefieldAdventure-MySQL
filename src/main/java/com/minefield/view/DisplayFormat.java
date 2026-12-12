package com.minefield.view;

import com.minefield.engine.modes.Challenges;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Định dạng hiển thị Swing. CSDL và archive tiếp tục dùng UTC, ISO và mili giây. */
final class DisplayFormat {
    static final String DATE_HINT = "dd/MM/yyyy";
    private static final String EMPTY = "—";
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss", Locale.ROOT).withZone(Challenges.ZONE);

    private DisplayFormat() {}

    static String date(LocalDate value) {
        return value == null ? EMPTY : DAY.format(value);
    }

    /** Ngày Daily và kỳ nhiệm vụ đã là ngày Việt Nam. */
    static String storedDate(String value) {
        if (value == null || value.isBlank()) return EMPTY;
        try {
            return date(LocalDate.parse(value));
        } catch (DateTimeParseException invalid) {
            return EMPTY;
        }
    }

    static LocalDate parseDate(String value) {
        String input = value.strip();
        if (input.isEmpty()) return null;
        return input.indexOf('/') >= 0 ? LocalDate.parse(input, DAY) : LocalDate.parse(input);
    }

    /** Chuyển dấu thời gian có offset hoặc DATETIME UTC sang giờ Việt Nam. */
    static String timestamp(String value) {
        if (value == null || value.isBlank()) return EMPTY;
        String iso = value.replace(' ', 'T');
        try {
            return STAMP.format(OffsetDateTime.parse(iso).toInstant());
        } catch (DateTimeParseException noOffset) {
            try {
                return STAMP.format(LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC));
            } catch (DateTimeParseException invalid) {
                return EMPTY;
            }
        }
    }

    static String seconds(Long millis) {
        return millis == null ? EMPTY : BigDecimal.valueOf(millis, 3).stripTrailingZeros().toPlainString() + " s";
    }

    /** Ngày bàn đã có cột riêng. Chỉ nhắc lại ngày kết thúc khi ván đi qua nửa đêm Việt Nam. */
    static String dailyFinishedAt(String value,String day) {
        String stamp=timestamp(value);
        String prefix=storedDate(day)+" ";
        return stamp.startsWith(prefix)?stamp.substring(prefix.length()):stamp;
    }
}
