package com.group.floodwarning.notification.strategy;

import com.group.floodwarning.notification.model.FloodReading;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.assertThrows;

class RiskAssessmentLimitationTest {

    /**
     * Deliberately failing test for Section 4.2. It only runs when -Ddemo.failure=true is passed,
     * so normal builds and CI stay green. FloodReading rejects negative numbers but not NaN, so a
     * faulty sensor value slips through validation and BasicRiskAssessmentStrategy returns NORMAL.
     */
    @Test
    @EnabledIfSystemProperty(named = "demo.failure", matches = "true")
    void assess_nanRiverLevel_shouldBeRejectedInsteadOfClassifiedNormal() {
        BasicRiskAssessmentStrategy strategy = new BasicRiskAssessmentStrategy();

        assertThrows(IllegalArgumentException.class,
                () -> strategy.assess(new FloodReading("Klang", Double.NaN, 10.0, "2026-12-01T10:00:00")));
    }
}