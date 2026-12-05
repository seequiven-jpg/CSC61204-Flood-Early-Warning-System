package com.group.floodwarning.WaterLevel;

import com.group.floodwarning.notification.model.FloodReading;
import com.group.floodwarning.notification.model.RiskLevel;
import com.group.floodwarning.notification.sender.FloodMonitoringService;
import com.group.floodwarning.notification.strategy.BasicRiskAssessmentStrategy;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RemainingBranchesTest {

    @Test
    void parseAndFormat_twoHourBoundaryAndNegative_acceptsBoundaryOnly() throws Exception {
        String html = "<html><body>"
                + "<tr><td>1</td><td>3116435</td><td>-</td><td>S1</td><td>KL</td><td>R1</td><td>0</td><td>0</td>"
                + "<td>  01/12/2026 16:00  </td><td>  2.00  </td><td>0</td><td>0</td><td>0</td><td>0</td>"
                + "<td>  2.00  </td><td>  3.00  </td><td>  4.00  </td><td>  ON  </td></tr>"
                + "</body></html>";

        Map<String, List<String>> parsed = WaterLevelTableParser.parse(new StringReader(html));
        LocalDateTime exactTwoHoursLater = LocalDateTime.of(2026, 12, 1, 18, 0);
        var exactBoundary = FloodStatusFormatter.format(parsed.get("3116435"), exactTwoHoursLater);

        List<String> negativeLevelRow = List.of(
                "1", "S2", "-", "S2", "KL", "R2", "0", "0",
                "01/12/2026 17:50", "-1.50", "0", "0", "0", "0",
                "2.00", "3.00", "4.00", "ON"
        );
        var negativeLevel = FloodStatusFormatter.format(negativeLevelRow, exactTwoHoursLater);

        assertAll(
                () -> assertEquals(new FloodStatusFormatter.Status("2.00 m", "MED", "4.00 m"), exactBoundary),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), negativeLevel)
        );
    }

    @Test
    void assessLatestReadings_escalateThenRecover_notifiesEachChange() throws Exception {
        BasicRiskAssessmentStrategy strategy = new BasicRiskAssessmentStrategy();
        List<String> events = new ArrayList<>();
        AtomicReference<List<FloodReading>> feed = new AtomicReference<>(List.of(
                new FloodReading("Klang", 2.2, 10.0, "t1"),
                new FloodReading("Gombak", 1.0, 5.0, "t1")
        ));

        FloodMonitoringService service = new FloodMonitoringService(feed::get, strategy);
        service.addObserver((reading, level) -> events.add(reading.location() + ":" + level));

        service.assessLatestReadings();
        feed.set(List.of(
                new FloodReading("Klang", 1.0, 5.0, "t2"),
                new FloodReading("Gombak", 4.1, 125.0, "t2")
        ));
        service.assessLatestReadings();

        assertEquals(List.of("Klang:ALERT", "Klang:NORMAL", "Gombak:DANGER"), events);
    }
}