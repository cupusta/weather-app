package com.example.weatherapp;

public class CityResult {
    public String name;
    public String country;
    public String state;
    public double lat;
    public double lon;

    public CityResult(String name, String country, String state, double lat, double lon) {
        this.name = name;
        this.country = country;
        this.state = state;
        this.lat = lat;
        this.lon = lon;
    }

    @Override
    public String toString() {
        if (state != null && !state.isEmpty()) {
            return name + ", " + state + ", " + country;
        }
        return name + ", " + country;
    }
}