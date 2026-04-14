package com.example.weatherapp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;

public class DatabaseService {
    private static final Logger log = LoggerFactory.getLogger(DatabaseService.class);
    private static final String DB_URL = "jdbc:sqlite:weather.db";

    public DatabaseService() {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS last_city (
                    id INTEGER PRIMARY KEY,
                    name TEXT,
                    country TEXT,
                    state TEXT,
                    lat REAL,
                    lon REAL
                )
            """);
            log.info("База данных инициализирована");
        } catch (SQLException e) {
            log.error("Ошибка инициализации БД", e);
        }
    }

    public void saveCity(CityResult city) {
        String sql = "INSERT OR REPLACE INTO last_city (id, name, country, state, lat, lon) VALUES (1, ?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, city.name);
            ps.setString(2, city.country);
            ps.setString(3, city.state);
            ps.setDouble(4, city.lat);
            ps.setDouble(5, city.lon);
            ps.executeUpdate();
            log.info("Город сохранён в БД: {}", city.name);
        } catch (SQLException e) {
            log.error("Ошибка сохранения города в БД", e);
        }
    }

    public CityResult loadLastCity() {
        String sql = "SELECT * FROM last_city WHERE id = 1";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return new CityResult(
                        rs.getString("name"),
                        rs.getString("country"),
                        rs.getString("state"),
                        rs.getDouble("lat"),
                        rs.getDouble("lon")
                );
            }
        } catch (SQLException e) {
            log.error("Ошибка загрузки города из БД", e);
        }
        return null;
    }
}