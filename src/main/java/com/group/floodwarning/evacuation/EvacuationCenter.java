package com.group.floodwarning.evacuation;
//a constructor class that sets and gets the neccessary info from JSON file to the UI
public class EvacuationCenter{
    private String name;
    private int capacity;
    private int occupied;
//an empty constructor for the JSON file to parse information onto
    public EvacuationCenter(){
    }
//getter and setter method for evac center name
    public String getName(){
        return name;
    }

    public void setName(String name){
        this.name = name;
    }
//getter and setter method for evac center capacity
    public int getCapacity(){
        return capacity;
    }

    public void setCapacity(int capacity){
        this.capacity = capacity;
    }
//getter and setter method for evac center current occupancy
    public int getOccupied(){
        return occupied;
    }
    public void setOccupied(int occupied){
        this.occupied = occupied;
    }
//returns total amount of spaces each evac center have
    public int getAvailableSpaces(){
        return capacity - occupied;
    }
//returns to see if the occupancy of center is full or available
    public String getVacancyStatus() {

        if (getAvailableSpaces() <= 0) {
            return "FULL";
        }
        return "AVAILABLE";
    }
}

