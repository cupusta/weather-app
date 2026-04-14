package com.example.weatherapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class WeatherService {
    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private final String apiKey;
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public WeatherService(String apiKey) {
        this.apiKey = apiKey;
    }

    public List<CityResult> searchCities(String query) throws WeatherException {
        String url = "http://api.openweathermap.org/geo/1.0/direct?q="
                + query + "&limit=5&appid=" + apiKey;
        log.info("Поиск города: {}", query);
        try {
            String body = get(url);
            JsonNode arr = mapper.readTree(body);
            List<CityResult> results = new ArrayList<>();
            for (JsonNode node : arr) {
                String name = node.path("name").asText();
                String country = node.path("country").asText();
                String state = node.path("state").asText("");
                double lat = node.path("lat").asDouble();
                double lon = node.path("lon").asDouble();
                results.add(new CityResult(name, country, state, lat, lon));
            }
            if (results.isEmpty()) throw new CityNotFoundException(query);
            return results;
        } catch (CityNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new WeatherException("Ошибка поиска города", e);
        }
    }

    public WeatherData getCurrentWeather(double lat, double lon) throws WeatherException {
        String url = "https://api.openweathermap.org/data/2.5/weather?lat=" + lat
                + "&lon=" + lon + "&appid=" + apiKey + "&units=metric&lang=ru";
        log.info("Запрос текущей погоды: lat={}, lon={}", lat, lon);
        try {
            String body = get(url);
            JsonNode root = mapper.readTree(body);
            WeatherData w = new WeatherData();
            w.cityName = root.path("name").asText();
            w.description = root.path("weather").get(0).path("description").asText();
            w.icon = root.path("weather").get(0).path("icon").asText();
            w.temp = root.path("main").path("temp").asDouble();
            w.feelsLike = root.path("main").path("feels_like").asDouble();
            w.tempMin = root.path("main").path("temp_min").asDouble();
            w.tempMax = root.path("main").path("temp_max").asDouble();
            w.humidity = root.path("main").path("humidity").asInt();
            w.pressure = root.path("main").path("pressure").asInt();
            w.windSpeed = root.path("wind").path("speed").asDouble();
            w.windDeg = root.path("wind").path("deg").asInt();
            w.cloudiness = root.path("clouds").path("all").asInt();
            w.rain = root.path("rain").path("1h").asDouble(0);
            return w;
        } catch (Exception e) {
            throw new WeatherException("Ошибка получения погоды", e);
        }
    }

    public List<ForecastDay> getForecast(double lat, double lon) throws WeatherException {
        String url = "https://api.openweathermap.org/data/2.5/forecast?lat=" + lat
                + "&lon=" + lon + "&appid=" + apiKey + "&units=metric&lang=ru";
        log.info("Запрос прогноза: lat={}, lon={}", lat, lon);
        try {
            String body = get(url);
            JsonNode root = mapper.readTree(body);
            JsonNode list = root.path("list");

            // группируем по дням, берём следующие 4 дня (не сегодня)
            LocalDate today = LocalDate.now();
            List<ForecastDay> result = new ArrayList<>();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM");

            String currentDate = "";
            double sumTemp = 0, minTemp = Double.MAX_VALUE, maxTemp = Double.MIN_VALUE;
            int count = 0;
            String desc = "", icon = "";
            String dayLabel = "";

            for (JsonNode item : list) {
                long dt = item.path("dt").asLong();
                LocalDate date = Instant.ofEpochSecond(dt)
                        .atZone(ZoneId.systemDefault()).toLocalDate();
                if (date.equals(today)) continue;

                String dateStr = date.format(fmt);
                if (!dateStr.equals(currentDate)) {
                    if (!currentDate.isEmpty() && result.size() < 4) {
                        result.add(new ForecastDay(dayLabel, desc, icon,
                                sumTemp / count, minTemp, maxTemp));
                    }
                    currentDate = dateStr;
                    dayLabel = dateStr;
                    sumTemp = 0; minTemp = Double.MAX_VALUE;
                    maxTemp = Double.MIN_VALUE; count = 0;
                }
                double temp = item.path("main").path("temp").asDouble();
                sumTemp += temp;
                minTemp = Math.min(minTemp, item.path("main").path("temp_min").asDouble());
                maxTemp = Math.max(maxTemp, item.path("main").path("temp_max").asDouble());
                desc = item.path("weather").get(0).path("description").asText();
                icon = item.path("weather").get(0).path("icon").asText();
                count++;
            }
            // последний день
            if (!currentDate.isEmpty() && result.size() < 4) {
                result.add(new ForecastDay(dayLabel, desc, icon,
                        sumTemp / count, minTemp, maxTemp));
            }
            return result;
        } catch (Exception e) {
            throw new WeatherException("Ошибка получения прогноза", e);
        }
    }

    private String get(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .build();
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString());
        return response.body();
    }
}