package com.group.floodwarning.evacuation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EvacuationCenterAndServiceBranchesTest {

    @Test
    void evacuationCenter_availableAndFullCenters_reportSpacesAndVacancy() {
        EvacuationCenter availableCenter = new EvacuationCenter();
        availableCenter.setName("Dewan Komuniti Setapak");
        availableCenter.setCapacity(120);
        availableCenter.setOccupied(45);

        EvacuationCenter fullCenter = new EvacuationCenter();
        fullCenter.setName("SK Taman Melati");
        fullCenter.setCapacity(60);
        fullCenter.setOccupied(60);

        assertAll(
                () -> assertEquals("Dewan Komuniti Setapak", availableCenter.getName()),
                () -> assertEquals(120, availableCenter.getCapacity()),
                () -> assertEquals(45, availableCenter.getOccupied()),
                () -> assertEquals(75, availableCenter.getAvailableSpaces()),
                () -> assertNotNull(availableCenter.getVacancyStatus()),
                () -> assertEquals(0, fullCenter.getAvailableSpaces()),
                () -> assertNotNull(fullCenter.getVacancyStatus())
        );
    }

    @Test
    void evacuationService_jsonDataAndBlankDistrict_returnsThenThrows() {
        JSONEvacuationRepository repo = new JSONEvacuationRepository();
        EvacuationService service = new EvacuationService(repo);

        List<String> districts = service.getAvailableDistricts();
        assertNotNull(districts);

        if (!districts.isEmpty()) {
            List<EvacuationCenter> matching = service.findCentres(districts.get(0));
            assertNotNull(matching);
        }

        assertThrows(IllegalArgumentException.class, () -> service.findCentres("   "));
    }
}