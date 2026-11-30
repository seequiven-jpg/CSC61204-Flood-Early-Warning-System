package com.group.floodwarning.WaterLevel;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

// Validate readings and format the water level and flood status.
final class FloodStatusFormatter {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private static final Duration MAX_READING_AGE = Duration.ofHours(2);
    // Identify the fields in each station table row
    private static final int TIMESTAMP_COLUMN = 8;
    private static final int LEVEL_COLUMN = 9;
    private static final int ALERT_COLUMN = 14;
    private static final int WARNING_COLUMN = 15;
    private static final int DANGER_COLUMN = 16;
    private static final int STATUS_COLUMN = 17;

    private FloodStatusFormatter() {}

    static Status format(List<String> row, LocalDateTime now) {
        // Check the thresholds and station status
        Thresholds thresholds = readThresholds(row);
        if (thresholds == null) {
            return unavailable(null);
        }

        double danger = thresholds.danger();
        if (!"ON".equals(row.get(STATUS_COLUMN))) {
            return unavailable(danger);
        }

        try {
            // Reject invalid readings
            LocalDateTime timestamp = LocalDateTime.parse(row.get(TIMESTAMP_COLUMN), TIMESTAMP);
            Duration age = Duration.between(timestamp, now);
            double level = Double.parseDouble(row.get(LEVEL_COLUMN));
            if (age.isNegative() || age.compareTo(MAX_READING_AGE) > 0
                    || !Double.isFinite(level) || level <= 0) {
                return unavailable(danger);
            }
            return new Status(inMeters(level), thresholds.categoryFor(level), inMeters(danger));
        } catch (NumberFormatException | DateTimeException failure) {
            return unavailable(danger);
        }
    }

    // Check that the alert, warning, and danger thresholds increase in order
    private static Thresholds readThresholds(List<String> row) {
        if (row == null || row.size() <= STATUS_COLUMN) {
            return null;
        }
        try {
            double alert = Double.parseDouble(row.get(ALERT_COLUMN));
            double warning = Double.parseDouble(row.get(WARNING_COLUMN));
            double danger = Double.parseDouble(row.get(DANGER_COLUMN));
            if (alert > 0 && alert < warning && warning < danger && Double.isFinite(danger)) {
                return new Thresholds(alert, warning, danger);
            }
        } catch (NumberFormatException failure) {
            return null;
        }
        return null;
    }

    // Keep the danger threshold visible when it is valid
    private static Status unavailable(Double danger) {
        String threshold = danger == null ? "UNAVAILABLE" : inMeters(danger);
        return new Status("UNAVAILABLE", "UNAVAILABLE", threshold);
    }

    private static String inMeters(double value) {
        return String.format(Locale.ROOT, "%.2f m", value);
    }

    record Status(String waterLevel, String category, String dangerThreshold) {}

    private record Thresholds(double alert, double warning, double danger) {
        // Check the highest threshold first
        String categoryFor(double level) {
            if (level >= danger) {
                return "DANGEROUS";
            }
            if (level >= warning) {
                return "HIGH";
            }
            if (level >= alert) {
                return "MED";
            }
            return "LOW";
        }
    }
}
