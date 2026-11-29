package com.group.floodwarning.evacuation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
//Java class that reads the JSON file and parses the information into EvacuationRepository
public class JSONEvacuationRepository implements EvacuationRepository {
// creates a map for district data of the evac centers
    private final Map<String,List<EvacuationCenter>> districtData;
    public JSONEvacuationRepository(){
        ObjectMapper mapper = new ObjectMapper();
        // find the file to be read and catches exceptions using try-catch method
        try(InputStream file = getClass().getResourceAsStream("/flood-centers.json")){
            if(file == null){
                throw new IllegalArgumentException("Flood-centers file not found");
            }
            districtData = mapper.readValue(file, new TypeReference<Map<String, List<EvacuationCenter>>>() {});
        }
        catch(IOException e){
            throw new IllegalArgumentException("Unable to read file", e);
        }
    }
    //parses information of the read JSON file and categorises the centers by their districts
    @Override
    public List<EvacuationCenter> getCentersByDistrict(String district){
        for(Map.Entry<String, List<EvacuationCenter>> entry : districtData.entrySet()){
            if(entry.getKey().equalsIgnoreCase(district.trim())){
                return entry.getValue();
            }
        }
        return new ArrayList<>();
    }
    //returns the list with all evac centers into an arraylist
    @Override
    public List<String> getAllDistricts() {

        return new ArrayList<>(districtData.keySet());
    }
}