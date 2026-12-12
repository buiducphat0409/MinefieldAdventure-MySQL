package com.minefield.model;

import java.time.LocalDate;

/** Hợp đồng đọc lịch sử giữa truy vấn, nghiệp vụ và giao diện. */
public final class AdminHistory {
    private AdminHistory() {}

    public enum History { TRANSACTIONS, USAGE, REWARDS }

    public record HistoryFilter(History kind, String search, String type, String subject,
            LocalDate start, LocalDate end, boolean oldest, int page) {
        public HistoryFilter {
            if (kind == null || page < 0 || LocalDate.MAX.equals(end)
                    || (start != null && end != null && start.isAfter(end)))
                throw new IllegalArgumentException("Invalid history filter");
        }
    }

    public record Event(String id, String username, String displayName, String type, String subject, Long quantity,
            Long unitPrice, Long gold, Long xp, String session, String stage, String period, String effect,
            String timestamp, String source, String status) {}
}
