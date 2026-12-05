package com.group.floodwarning.water;

import com.group.floodwarning.evacuation.EvacuationCenter;
import com.group.floodwarning.evacuation.JSONEvacuationRepository;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.io.StringReader;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KlFloodIndicatorAndRepoCoverageTest {

    private static List<String> row(String id, String altId, String ts, String level,
                                    String alert, String warning, String danger, String status) {
        return List.of(
                "1", id, altId, "Station", "District", "River",
                "0", "0", ts, level,
                "0", "0", "0", "0",
                alert, warning, danger, status
        );
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<String>> invokeReadStations(String html) throws Exception {
        Method m = KlFloodIndicator.class.getDeclaredMethod("readStations", Reader.class);
        m.setAccessible(true);
        return (Map<String, List<String>>) m.invoke(null, new StringReader(html));
    }

    private static String invokeFormat(String location, List<String> r, LocalDateTime now) throws Exception {
        Method m = KlFloodIndicator.class.getDeclaredMethod("format", String.class, List.class, LocalDateTime.class);
        m.setAccessible(true);
        return (String) m.invoke(null, location, r, now);
    }

    @Test
    void klFloodIndicator_allStatusCategories_formatsExpectedText() throws Exception {
        String html = "<table>"
                + "<tr><td>1</td><td>ST1</td><td>-</td><td>S</td><td>D</td><td>R</td><td>0</td><td>0</td>"
                + "<td>01/12/2026 18:20</td><td>1.20</td><td>0</td><td>0</td><td>0</td><td>0</td>"
                + "<td>2.00</td><td>3.00</td><td>4.00</td><td>ON</td></tr>"
                + "<tr><td>1</td><td>-</td><td>ALT1</td><td>S</td><td>D</td><td>R</td><td>0</td><td>0</td>"
                + "<td>01/12/2026 18:20</td><td>3.20</td><td>0</td><td>0</td><td>0</td><td>0</td>"
                + "<td>2.00</td><td>3.00</td><td>4.00</td><td>ON</td></tr>"
                + "</table>";

        Map<String, List<String>> parsed = invokeReadStations(html);
        LocalDateTime now = LocalDateTime.of(2026, 12, 1, 18, 30);

        String low = invokeFormat("LocLow", row("1", "-", "01/12/2026 18:20", "1.20", "2.00", "3.00", "4.00", "ON"), now);
        String med = invokeFormat("LocMed", row("1", "-", "01/12/2026 18:20", "2.10", "2.00", "3.00", "4.00", "ON"), now);
        String high = invokeFormat("LocHigh", row("1", "-", "01/12/2026 18:20", "3.10", "2.00", "3.00", "4.00", "ON"), now);
        String danger = invokeFormat("LocDanger", row("1", "-", "01/12/2026 18:20", "4.50", "2.00", "3.00", "4.00", "ON"), now);
        String stale = invokeFormat("LocStale", row("1", "-", "01/12/2026 12:00", "1.20", "2.00", "3.00", "4.00", "ON"), now);
        String future = invokeFormat("LocFuture", row("1", "-", "01/12/2026 19:00", "1.20", "2.00", "3.00", "4.00", "ON"), now);
        String off = invokeFormat("LocOff", row("1", "-", "01/12/2026 18:20", "1.20", "2.00", "3.00", "4.00", "OFF"), now);
        String badThresh = invokeFormat("LocBadThresh", row("1", "-", "01/12/2026 18:20", "1.20", "3.00", "2.00", "4.00", "ON"), now);
        String badParse = invokeFormat("LocBadParse", row("1", "-", "01/12/2026 18:20", "abc", "2.00", "3.00", "4.00", "ON"), now);

        String checked = KlFloodIndicator.check();

        assertAll(
                () -> assertEquals(2, parsed.size()),
                () -> assertTrue(low.contains("LOW")),
                () -> assertTrue(med.contains("MED")),
                () -> assertTrue(high.contains("HIGH")),
                () -> assertTrue(danger.contains("DANGEROUS")),
                () -> assertTrue(stale.contains("UNAVAILABLE")),
                () -> assertTrue(future.contains("UNAVAILABLE")),
                () -> assertTrue(off.contains("UNAVAILABLE")),
                () -> assertTrue(badThresh.contains("UNAVAILABLE")),
                () -> assertTrue(badParse.contains("UNAVAILABLE")),
                () -> assertNotNull(checked),
                () -> assertFalse(checked.isBlank())
        );
    }

    @Test
    void jsonRepository_unknownDistrict_returnsEmptyList() {
        JSONEvacuationRepository repo = new JSONEvacuationRepository();
        List<String> districts = repo.getAllDistricts();
        List<EvacuationCenter> unknown = repo.getCentersByDistrict("NonExistentDistrictXYZ");

        assertAll(
                () -> assertNotNull(districts),
                () -> assertNotNull(unknown),
                () -> assertTrue(unknown.isEmpty())
        );
    }
}