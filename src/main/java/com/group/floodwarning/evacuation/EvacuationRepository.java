package com.group.floodwarning.evacuation;

import java.util.List;

public interface EvacuationRepository {
    List<EvacuationCenter> getCentersByDistrict(String district);

    List<String> getAllDistricts();
}

