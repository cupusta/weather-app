package com.example.weatherapp;

public class CityNotFoundException extends WeatherException {
    public CityNotFoundException(String city) {
        super("Город не найден: " + city);
    }
}