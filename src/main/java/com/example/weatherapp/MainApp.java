package com.example.weatherapp;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class MainApp extends Application {
    private static final Logger log = LoggerFactory.getLogger(MainApp.class);
    private static final String API_KEY = "f7766a612b6266fdeef71537eb025cf5";

    private final WeatherService weatherService = new WeatherService(API_KEY);
    private final DatabaseService dbService = new DatabaseService();

    private TextField searchField;
    private ListView<CityResult> suggestionList;
    private VBox weatherBox;
    private VBox forecastBox;
    private CityResult selectedCity;
    private boolean isSettingText = false;

    @Override
    public void start(Stage stage) {
        // --- Поиск ---
        searchField = new TextField();
        searchField.setPromptText("Введите город...");
        searchField.setPrefWidth(300);

        suggestionList = new ListView<>();
        suggestionList.setVisible(false);
        suggestionList.setPrefHeight(150);
        suggestionList.setPrefWidth(300);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (isSettingText) return;  // ← игнорируем программную смену текста
            if (newVal.length() < 2) {
                suggestionList.setVisible(false);
                return;
            }
            new Thread(() -> {
                try {
                    List<CityResult> cities = weatherService.searchCities(newVal);
                    Platform.runLater(() -> {
                        suggestionList.getItems().setAll(cities);
                        suggestionList.setVisible(true);
                    });
                } catch (CityNotFoundException e) {
                    Platform.runLater(() -> suggestionList.setVisible(false));
                } catch (WeatherException e) {
                    log.error("Ошибка поиска", e);
                }
            }).start();
        });

        suggestionList.setOnMouseClicked(e -> {
            CityResult city = suggestionList.getSelectionModel().getSelectedItem();
            if (city != null) {
                selectedCity = city;
                isSettingText = true;           // ← блокируем listener
                searchField.setText(city.toString());
                isSettingText = false;          // ← разблокируем
                suggestionList.setVisible(false);
                log.info("Пользователь выбрал город: {}", city);
                dbService.saveCity(city);
                loadWeather(city);
            }
        });

        Button searchBtn = new Button("Найти");
        searchBtn.setOnAction(e -> {
            if (selectedCity != null) loadWeather(selectedCity);
        });

        HBox searchBox = new HBox(8, searchField, searchBtn);
        searchBox.setAlignment(Pos.CENTER);

        StackPane searchPane = new StackPane();
        VBox dropDown = new VBox(suggestionList);
        dropDown.setAlignment(Pos.TOP_CENTER);
        searchPane.getChildren().addAll(searchBox, dropDown);
        StackPane.setAlignment(dropDown, Pos.BOTTOM_CENTER);
        dropDown.setTranslateY(40);

        // --- Погода ---
        weatherBox = new VBox(8);
        weatherBox.setAlignment(Pos.CENTER);
        weatherBox.setPadding(new Insets(10));

        forecastBox = new VBox(8);
        forecastBox.setAlignment(Pos.CENTER);
        forecastBox.setPadding(new Insets(10));

        VBox root = new VBox(15, searchPane, weatherBox, new Separator(), forecastBox);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_CENTER);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);

        stage.setTitle("Погода");
        stage.setScene(new Scene(scroll, 500, 700));
        stage.show();

        // загружаем последний город из БД
        CityResult last = dbService.loadLastCity();
        if (last != null) {
            log.info("Загружаем последний город из БД: {}", last.name);
            selectedCity = last;
            isSettingText = true;
            searchField.setText(last.toString());
            isSettingText = false;
            loadWeather(last);
        }
    }

    private void loadWeather(CityResult city) {
        new Thread(() -> {
            try {
                WeatherData w = weatherService.getCurrentWeather(city.lat, city.lon);
                List<ForecastDay> forecast = weatherService.getForecast(city.lat, city.lon);
                Platform.runLater(() -> showWeather(w, forecast));
            } catch (WeatherException e) {
                log.error("Ошибка загрузки погоды для {}", city.name, e);
                Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Не удалось загрузить погоду: " + e.getMessage())
                                .showAndWait()
                );
            }
        }).start();
    }

    private void showWeather(WeatherData w, List<ForecastDay> forecast) {
        weatherBox.getChildren().clear();
        forecastBox.getChildren().clear();

        // иконка
        String iconUrl = "https://openweathermap.org/img/wn/" + w.icon + "@2x.png";
        ImageView iconView = new ImageView(new Image(iconUrl, true));
        iconView.setFitWidth(80);
        iconView.setFitHeight(80);

        Label city = new Label(w.cityName);
        city.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        Label desc = new Label(w.description);
        desc.setStyle("-fx-font-size: 14px;");

        Label temp = new Label(String.format("%.1f°C", w.temp));
        temp.setStyle("-fx-font-size: 36px; -fx-font-weight: bold;");

        Label feels = new Label(String.format("Ощущается как %.1f°C", w.feelsLike));
        Label minMax = new Label(String.format("Мин: %.1f°C  Макс: %.1f°C", w.tempMin, w.tempMax));
        Label humidity = new Label("Влажность: " + w.humidity + "%");
        Label pressure = new Label("Давление: " + w.pressure + " гПа");
        Label wind = new Label(String.format("Ветер: %.1f м/с, %s", w.windSpeed, w.getWindDirection()));
        Label clouds = new Label("Облачность: " + w.cloudiness + "%");
        Label rain = new Label("Осадки: " + (w.rain > 0 ? w.rain + " мм/ч" : "нет"));

        weatherBox.getChildren().addAll(
                iconView, city, desc, temp, feels, minMax,
                humidity, pressure, wind, clouds, rain
        );

        // прогноз на 4 дня
        Label forecastTitle = new Label("Прогноз на 4 дня");
        forecastTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        forecastBox.getChildren().add(forecastTitle);

        HBox forecastRow = new HBox(10);
        forecastRow.setAlignment(Pos.CENTER);

        for (ForecastDay day : forecast) {
            VBox dayBox = new VBox(5);
            dayBox.setAlignment(Pos.CENTER);
            dayBox.setPadding(new Insets(8));
            dayBox.setStyle("-fx-border-color: #cccccc; -fx-border-radius: 5;");

            String dayIconUrl = "https://openweathermap.org/img/wn/" + day.icon + "@2x.png";
            ImageView dayIcon = new ImageView(new Image(dayIconUrl, true));
            dayIcon.setFitWidth(40);
            dayIcon.setFitHeight(40);

            dayBox.getChildren().addAll(
                    new Label(day.date),
                    dayIcon,
                    new Label(day.description),
                    new Label(String.format("%.1f°C", day.tempAvg)),
                    new Label(String.format("%.1f / %.1f", day.tempMin, day.tempMax))
            );
            forecastRow.getChildren().add(dayBox);
        }
        forecastBox.getChildren().add(forecastRow);
        log.info("Погода отображена для города: {}", w.cityName);
    }

    public static void main(String[] args) {
        launch();
    }
}