package com.example.weatherapp;

public class ForecastDay {
    public String date;
    public String description;
    public String icon;
    public double tempAvg;
    public double tempMin;
    public double tempMax;

    public ForecastDay(String date, String description, String icon,
                       double tempAvg, double tempMin, double tempMax) {
        this.date = date;
        this.description = description;
        this.icon = icon;
        this.tempAvg = tempAvg;
        this.tempMin = tempMin;
        this.tempMax = tempMax;
    }
}