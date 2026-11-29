package com.group.floodwarning.evacuation;

public class EvacuationCenter{
    private String name;
    private int capacity;
    private int occupied;

    public EvacuationCenter(){
    }

    public String getName(){
        return name;
    }

    public void setName(String name){
        this.name = name;
    }

    public int getCapacity(){
        return capacity;
    }

    public void setCapacity(int capacity){
        this.capacity = capacity;
    }

    public int getOccupied(){
        return occupied;
    }
    public void setOccupied(int occupied){
        this.occupied = occupied;
    }

    public int getAvailableSpaces(){
        return capacity - occupied;
    }

    public String getVacancyStatus() {

        if (getAvailableSpaces() <= 0) {
            return "FULL";
        }
        return "FULL";
    }
}

