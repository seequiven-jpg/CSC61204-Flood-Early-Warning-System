package com.group.floodwarning.evacuation;

import java.util.List;
//interface class for the JSON repository file to use and store the neccessary information into
public interface EvacuationRepository {
    List<EvacuationCenter> getCentersByDistrict(String district);

    List<String> getAllDistricts();
}

