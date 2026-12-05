package com.group.floodwarning.WaterLevel;

import com.group.floodwarning.water.KlFloodIndicator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class KlFloodIndicatorTest {

    @Test
    void check_liveData_containsMonitoredStationNames() {
        String output = KlFloodIndicator.check();
        assertTrue(output.contains("Kuala Lumpur (Sg. Klang di Jambatan Tun Perak)"));
        assertTrue(output.contains("Kajang (Sg. Langat di Taman West Country)"));
    }
}