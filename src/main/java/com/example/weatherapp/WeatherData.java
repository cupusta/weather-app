package com.example.weatherapp;

public class WeatherData {
    public String cityName;
    public String description;
    public String icon;
    public double temp;
    public double feelsLike;
    public double tempMin;
    public double tempMax;
    public int humidity;
    public int pressure;
    public double windSpeed;
    public int windDeg;
    public int cloudiness;
    public double rain;  // осадки за последний час, может быть 0

    public String getWindDirection() {
        String[] dirs = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
        int index = (int) Math.round(windDeg / 45.0) % 8;
        return dirs[index];
    }
}