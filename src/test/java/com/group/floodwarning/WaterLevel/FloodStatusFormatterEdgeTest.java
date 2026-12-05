package com.group.floodwarning.WaterLevel;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FloodStatusFormatterEdgeTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 18, 30);

    private static List<String> rowWith(String ts, String level, String alert, String warning, String danger, String status) {
        return List.of(
                "1", "ST-01", "-", "Station 1", "District 1", "River 1",
                "0", "0", ts, level,
                "0", "0", "0", "0",
                alert, warning, danger, status
        );
    }

    @Test
    void format_nullShortAndInvalidRows_returnsUnavailableOrCategory() {
        FloodStatusFormatter.Status nullRowStatus = FloodStatusFormatter.format(null, NOW);
        FloodStatusFormatter.Status shortRowStatus = FloodStatusFormatter.format(List.of("1", "2"), NOW);
        FloodStatusFormatter.Status zeroAlertStatus = FloodStatusFormatter.format(
                rowWith("01/12/2026 18:25", "1.00", "0", "2.00", "3.00", "ON"), NOW);
        FloodStatusFormatter.Status infiniteDangerStatus = FloodStatusFormatter.format(
                rowWith("01/12/2026 18:25", "1.00", "1.00", "2.00", "Infinity", "ON"), NOW);

        FloodStatusFormatter.Status lowStatus = FloodStatusFormatter.format(
                rowWith("01/12/2026 18:25", "0.80", "1.50", "2.50", "3.50", "ON"), NOW);
        FloodStatusFormatter.Status medStatus = FloodStatusFormatter.format(
                rowWith("01/12/2026 18:25", "1.75", "1.50", "2.50", "3.50", "ON"), NOW);
        FloodStatusFormatter.Status highStatus = FloodStatusFormatter.format(
                rowWith("01/12/2026 18:25", "2.75", "1.50", "2.50", "3.50", "ON"), NOW);
        FloodStatusFormatter.Status dangerousStatus = FloodStatusFormatter.format(
                rowWith("01/12/2026 18:25", "3.80", "1.50", "2.50", "3.50", "ON"), NOW);

        assertAll(
                () -> assertEquals("UNAVAILABLE", nullRowStatus.waterLevel()),
                () -> assertEquals("UNAVAILABLE", nullRowStatus.dangerThreshold()),
                () -> assertEquals("UNAVAILABLE", shortRowStatus.waterLevel()),
                () -> assertEquals("UNAVAILABLE", zeroAlertStatus.waterLevel()),
                () -> assertEquals("UNAVAILABLE", infiniteDangerStatus.waterLevel()),
                () -> assertEquals("LOW", lowStatus.category()),
                () -> assertEquals("0.80 m", lowStatus.waterLevel()),
                () -> assertEquals("MED", medStatus.category()),
                () -> assertEquals("HIGH", highStatus.category()),
                () -> assertEquals("DANGEROUS", dangerousStatus.category()),
                () -> assertEquals("3.50 m", dangerousStatus.dangerThreshold())
        );
    }
}