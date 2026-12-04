package com.group.floodwarning.WaterLevel;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.io.StringReader;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

class WaterLevelScreenTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-04T12:00:00Z"),
            ZoneId.of("Asia/Kuala_Lumpur"));

    @Test
    void parsesStationDataAndDisplaysItInTheEmbeddedWaterTable() throws Exception {
        List<String> row = new ArrayList<>(Collections.nCopies(18, "-"));
        row.set(1, "3116435");
        row.set(8, "04/12/2026 19:30");
        row.set(9, "5.2");
        row.set(14, "2");
        row.set(15, "3");
        row.set(16, "4");
        row.set(17, "ON");
        String html = "<table><tr><td>" + String.join("</td><td>", row) + "</td></tr></table>";
        Map<String, List<String>> parsed = WaterLevelTableParser.parse(new StringReader(html));
        var generator = new FloodReportGenerator(state -> parsed, CLOCK);
        JTable table = onEdt(() -> findTable(WaterLevelScreen.createContent(generator)));
        awaitRows(table);
        onEdt(() -> {
            assertEquals("5.20 m", table.getValueAt(0, 1));
            assertEquals("4.00 m", table.getValueAt(0, 2));
            assertEquals("Dangerous", table.getValueAt(0, 3));
            assertEquals("UNAVAILABLE", table.getValueAt(1, 1));
            assertFalse(table.isCellEditable(0, 1));
            return null;
        });
    }

    @Test
    void failedRequestsShowUnavailableInsteadOfSafeReadings() throws Exception {
        var generator = new FloodReportGenerator(state -> { throw new IOException("Offline"); }, CLOCK);
        JTable table = onEdt(() -> findTable(WaterLevelScreen.createContent(generator)));
        awaitRows(table);
        onEdt(() -> {
            for (int row = 0; row < table.getRowCount(); row++) {
                assertEquals("UNAVAILABLE", table.getValueAt(row, 1));
                assertEquals("Unavailable", table.getValueAt(row, 3));
            }
            return null;
        });
    }

    private static void awaitRows(JTable table) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (onEdt(() -> table.getRowCount() == 10)) {
                return;
            }
            Thread.sleep(20);
        }
        fail("Water table did not finish loading");
    }

    private static JTable findTable(Component component) {
        if (component instanceof JTable table) {
            return table;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTable table = findTable(child);
                if (table != null) {
                    return table;
                }
            }
        }
        return null;
    }

    private static <T> T onEdt(Supplier<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action::get);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
