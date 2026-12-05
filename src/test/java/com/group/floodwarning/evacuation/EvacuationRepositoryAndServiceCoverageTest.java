package com.group.floodwarning.evacuation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvacuationRepositoryAndServiceCoverageTest {

    @Test
    void findCentres_lowercaseAndUnknownDistrict_returnsMatchOrEmpty() {
        JSONEvacuationRepository repo = new JSONEvacuationRepository();
        EvacuationService service = new EvacuationService(repo);

        List<String> districts = service.getAvailableDistricts();
        assertFalse(districts.isEmpty());
        assertEquals(repo.getAllDistricts(), districts);

        String firstDistrict = districts.get(0);
        List<EvacuationCenter> centers = service.findCentres(firstDistrict.toLowerCase());
        List<EvacuationCenter> missingCenters = service.findCentres("NonExistentDistrictXYZ");

        assertAll(
                () -> assertFalse(centers.isEmpty()),
                () -> assertTrue(missingCenters.isEmpty())
        );
    }
}